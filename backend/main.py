"""EduVault Companion REST API (FastAPI).

Serves the academic catalog from the EduVault SQLite database (`academic_hub.db`)
as clean JSON endpoints for the native Android client without altering the
existing Streamlit web application or database.
"""

from __future__ import annotations

import os
import sqlite3
from pathlib import Path
from typing import Any

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware

BASE_DIR = Path(__file__).resolve().parent
DB_PATH = Path(os.environ.get("EDUVAULT_DB_PATH", str(BASE_DIR / "academic_hub.db")))

app = FastAPI(
    title="EduVault API",
    description="REST API serving R25 CSE academic resources for VNR VJIET.",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["GET"],
    allow_headers=["*"],
)


def _connect() -> sqlite3.Connection:
    if not DB_PATH.exists():
        raise HTTPException(status_code=500, detail=f"Database not found at {DB_PATH}")
    # Open read-only via SQLite URI so the academic database is never modified
    uri = f"file:{DB_PATH.as_posix()}?mode=ro"
    conn = sqlite3.connect(uri, uri=True)
    conn.row_factory = sqlite3.Row
    return conn


def _rows(conn: sqlite3.Connection, sql: str, params: tuple[Any, ...] = ()) -> list[dict[str, Any]]:
    return [dict(row) for row in conn.execute(sql, params).fetchall()]


@app.get("/api/v1/health")
def health() -> dict[str, Any]:
    with _connect() as conn:
        semesters = conn.execute("SELECT COUNT(*) FROM semesters").fetchone()[0]
        subjects = conn.execute("SELECT COUNT(*) FROM subjects").fetchone()[0]
        resources = conn.execute("SELECT COUNT(*) FROM resources").fetchone()[0]
    return {
        "status": "ok",
        "semesters": semesters,
        "subjects": subjects,
        "resources": resources,
    }


@app.get("/api/v1/catalog")
def get_catalog() -> dict[str, Any]:
    with _connect() as conn:
        semesters_out: list[dict[str, Any]] = []
        for sem in _rows(conn, "SELECT * FROM semesters ORDER BY id"):
            subjects_out: list[dict[str, Any]] = []
            for sub in _rows(
                conn,
                "SELECT * FROM subjects WHERE semester_id = ? ORDER BY id",
                (sem["id"],),
            ):
                resources_out = [
                    {
                        "id": r["id"],
                        "subject_id": r["subject_id"],
                        "unit": r["unit"] or "",
                        "type": r["type"] or "",
                        "file_name": r["file_name"],
                        "url": r["url"],
                        "description": r["description"] or "",
                        "website": r["website"] or "",
                        "source_regulation": r["source_regulation"] or "R25",
                    }
                    for r in _rows(
                        conn,
                        "SELECT * FROM resources WHERE subject_id = ? ORDER BY id",
                        (sub["id"],),
                    )
                ]
                subjects_out.append(
                    {
                        "id": sub["id"],
                        "semester_id": sub["semester_id"],
                        "code": sub["code"],
                        "name": sub["name"],
                        "is_theory": bool(sub["is_theory"]),
                        "mapping_note": (
                            "MFCS resources from the supplied hub are mapped here; verify topic-by-topic against the R25 syllabus."
                            if sub["code"] == "25PC1CS204"
                            else ""
                        ),
                        "resources": resources_out,
                    }
                )
            semesters_out.append(
                {
                    "id": sem["id"],
                    "semester_key": sem["semester_key"],
                    "name": sem["name"],
                    "subjects": subjects_out,
                }
            )
    return {
        "version": 1,
        "title": "CSE R25 — 4-Semester Study Resource Hub",
        "regulation": "R25",
        "branch": "Computer Science and Engineering",
        "college": "VNR Vignana Jyothi Institute of Engineering and Technology",
        "semesters": semesters_out,
    }


@app.get("/api/v1/semesters")
def list_semesters() -> list[dict[str, Any]]:
    with _connect() as conn:
        return _rows(conn, "SELECT * FROM semesters ORDER BY id")


@app.get("/api/v1/semesters/{semester_key}/subjects")
def list_subjects(semester_key: str, theory_only: bool = False) -> list[dict[str, Any]]:
    with _connect() as conn:
        sem = conn.execute(
            "SELECT id FROM semesters WHERE semester_key = ?", (semester_key,)
        ).fetchone()
        if sem is None:
            raise HTTPException(status_code=404, detail="Semester not found")
        sql = "SELECT * FROM subjects WHERE semester_id = ?"
        if theory_only:
            sql += " AND is_theory = 1"
        sql += " ORDER BY id"
        return _rows(conn, sql, (sem["id"],))


@app.get("/api/v1/subjects/{subject_id}/resources")
def list_resources(subject_id: int) -> list[dict[str, Any]]:
    with _connect() as conn:
        return _rows(conn, "SELECT * FROM resources WHERE subject_id = ? ORDER BY id", (subject_id,))


@app.get("/api/v1/search")
def search(q: str = Query(..., min_length=1)) -> list[dict[str, Any]]:
    pattern = f"%{q.strip().lower()}%"
    with _connect() as conn:
        return _rows(
            conn,
            """
            SELECT resources.*, subjects.code AS subject_code, subjects.name AS subject_name,
                   subjects.is_theory, semesters.name AS semester_name, semesters.semester_key
            FROM resources
            JOIN subjects ON subjects.id = resources.subject_id
            JOIN semesters ON semesters.id = subjects.semester_id
            WHERE LOWER(subjects.name) LIKE ?
               OR LOWER(subjects.code) LIKE ?
               OR LOWER(resources.file_name) LIKE ?
               OR LOWER(resources.unit) LIKE ?
               OR LOWER(resources.type) LIKE ?
            ORDER BY resources.id
            """,
            (pattern, pattern, pattern, pattern, pattern),
        )
