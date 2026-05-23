import json
from datetime import date, datetime
from decimal import Decimal
from typing import Any, Optional

from database import get_connection
from config import SECLAB_BUSINESS_DATABASE
from event_repository import ensure_schema as ensure_learning_event_schema
from profile_dashboard_repository import get_profile_dashboard
from profile_repository import ensure_profile_schema, get_latest_student_profile
from training_repository import ensure_training_schema


USER_SERVICE_SCHEMA = SECLAB_BUSINESS_DATABASE

DIMENSION_FIELDS = [
    ("knowledge_mastery", "知识掌握", "knowledge_mastery_score"),
    ("troubleshooting", "排障能力", "troubleshooting_score"),
    ("autonomy", "自主探索", "autonomy_score"),
    ("ai_collaboration", "AI 协同", "ai_collaboration_score"),
    ("engagement", "学习投入", "engagement_score"),
]


def _ensure_teacher_source_schemas() -> None:
    ensure_profile_schema()
    ensure_training_schema()
    ensure_learning_event_schema()


def _json_loads(value: Any, default: Any = None) -> Any:
    if value is None:
        return default
    if isinstance(value, (dict, list)):
        return value
    try:
        return json.loads(value)
    except (TypeError, json.JSONDecodeError):
        return default


def _json_field(source: Any, *keys: str, default: Any = None) -> Any:
    data = _json_loads(source, {})
    current: Any = data
    for key in keys:
        if not isinstance(current, dict) or key not in current:
            return default
        current = current[key]
    return current


def _to_float(value: Any, default: float = 0.0) -> float:
    if value is None:
        return default
    if isinstance(value, Decimal):
        return float(value)
    try:
        return float(value)
    except (TypeError, ValueError):
        return default


def _to_int(value: Any, default: int = 0) -> int:
    if value is None:
        return default
    try:
        return int(value)
    except (TypeError, ValueError):
        return default


def _iso(value: Any) -> Optional[str]:
    if value is None:
        return None
    if isinstance(value, (datetime, date)):
        return value.isoformat()
    return str(value)


def _round(value: Any) -> float:
    return round(_to_float(value), 2)


def _table_exists(cursor, schema: str, table: str) -> bool:
    cursor.execute(
        """
        SELECT COUNT(*) AS count
        FROM information_schema.tables
        WHERE table_schema = %(schema)s AND table_name = %(table)s
        """,
        {"schema": schema, "table": table},
    )
    return _to_int((cursor.fetchone() or {}).get("count")) > 0


def _qualified_table(schema: str, table: str) -> str:
    schema = schema.replace("`", "``")
    table = table.replace("`", "``")
    return f"`{schema}`.`{table}`"


def _profile_schema_name(cursor) -> str:
    cursor.execute("SELECT DATABASE() AS db_name")
    return str((cursor.fetchone() or {}).get("db_name") or "")


def _fetch_users(cursor) -> dict[int, dict[str, Any]]:
    if not _table_exists(cursor, USER_SERVICE_SCHEMA, "user"):
        return {}
    cursor.execute(
        f"""
        SELECT
            u.user_id,
            u.user_student_number,
            u.user_name,
            u.user_image,
            u.user_academy,
            u.user_email,
            u.user_tel,
            u.user_gender,
            u.class_id_class_id AS class_id,
            c.class_name,
            u.create_time,
            u.is_deleted
        FROM {_qualified_table(USER_SERVICE_SCHEMA, "user")} u
        LEFT JOIN {_qualified_table(USER_SERVICE_SCHEMA, "class")} c
          ON c.class_id = u.class_id_class_id
        WHERE (u.is_admin IS NULL OR u.is_admin = b'0' OR u.is_admin = 0)
          AND COALESCE(u.is_deleted, 0) = 0
        """,
    )
    return {
        _to_int(row.get("user_id")): row
        for row in cursor.fetchall() or []
        if row.get("user_id") is not None
    }


def _fetch_classes(cursor) -> dict[int, dict[str, Any]]:
    if not _table_exists(cursor, USER_SERVICE_SCHEMA, "class"):
        return {}
    cursor.execute(
        f"""
        SELECT class_id, class_name, class_detail
        FROM {_qualified_table(USER_SERVICE_SCHEMA, "class")}
        WHERE COALESCE(is_end, 0) = 0
        ORDER BY class_id ASC
        """,
    )
    return {
        _to_int(row.get("class_id")): row
        for row in cursor.fetchall() or []
        if row.get("class_id") is not None
    }


def _fetch_latest_profiles(cursor, class_id: Optional[int] = None) -> list[dict[str, Any]]:
    params: dict[str, Any] = {}
    class_filter = ""
    if class_id is not None:
        params["class_id"] = class_id
        class_filter = "AND s.class_id = %(class_id)s"
    cursor.execute(
        f"""
        SELECT s.*
        FROM student_profile_snapshot s
        JOIN (
            SELECT user_id, MAX(computed_at) AS computed_at
            FROM student_profile_snapshot
            GROUP BY user_id
        ) latest
          ON latest.user_id = s.user_id AND latest.computed_at = s.computed_at
        WHERE 1 = 1 {class_filter}
        ORDER BY s.computed_at DESC, s.created_at DESC
        """,
        params,
    )
    return list(cursor.fetchall() or [])


def _fetch_attempt_stats(cursor) -> dict[int, dict[str, Any]]:
    cursor.execute(
        """
        SELECT
            gqa.user_id,
            COUNT(*) AS attempt_count,
            AVG(gqa.score) AS average_score,
            MAX(gqa.submitted_at) AS last_attempt_at
        FROM generated_question_attempt gqa
        GROUP BY gqa.user_id
        """,
    )
    return {_to_int(row.get("user_id")): row for row in cursor.fetchall() or []}


def _fetch_training_submit_counts(cursor) -> dict[int, int]:
    profile_schema = _profile_schema_name(cursor)
    if not _table_exists(cursor, profile_schema, "question_submission"):
        return {}
    cursor.execute(
        """
        SELECT user_id, COUNT(*) AS submit_count
        FROM question_submission
        WHERE question_source = 'personalized_training'
        GROUP BY user_id
        """,
    )
    return {_to_int(row.get("user_id")): _to_int(row.get("submit_count")) for row in cursor.fetchall() or []}


def _fetch_last_active(cursor) -> dict[int, str]:
    cursor.execute(
        """
        SELECT user_id, MAX(ts) AS last_active_at
        FROM (
            SELECT user_id, event_time AS ts FROM learning_event
            UNION ALL
            SELECT user_id, submitted_at AS ts FROM generated_question_attempt
            UNION ALL
            SELECT user_id, created_at AS ts FROM training_session
        ) activity
        WHERE user_id IS NOT NULL
        GROUP BY user_id
        """,
    )
    return {
        _to_int(row.get("user_id")): _iso(row.get("last_active_at")) or ""
        for row in cursor.fetchall() or []
    }


def _student_name(user: Optional[dict[str, Any]], user_id: int) -> str:
    if user:
        return str(user.get("user_name") or user.get("user_student_number") or f"用户 {user_id}")
    return f"用户 {user_id}"


def _student_item(
    profile: dict[str, Any],
    users: dict[int, dict[str, Any]],
    attempt_stats: dict[int, dict[str, Any]],
    submit_counts: dict[int, int],
    last_active: dict[int, str],
) -> dict[str, Any]:
    user_id = _to_int(profile.get("user_id"))
    user = users.get(user_id)
    attempts = attempt_stats.get(user_id, {})
    return {
        "userId": user_id,
        "username": str((user or {}).get("user_student_number") or user_id),
        "nickname": _student_name(user, user_id),
        "avatarUrl": (user or {}).get("user_image"),
        "classId": _to_int(profile.get("class_id")) if profile.get("class_id") is not None else (user or {}).get("class_id"),
        "className": (user or {}).get("class_name"),
        "overallScore": _round(profile.get("overall_score")),
        "knowledgeMasteryScore": _round(profile.get("knowledge_mastery_score")),
        "troubleshootingScore": _round(profile.get("troubleshooting_score")),
        "autonomyScore": _round(profile.get("autonomy_score")),
        "aiCollaborationScore": _round(profile.get("ai_collaboration_score")),
        "engagementScore": _round(profile.get("engagement_score")),
        "trainingQuestionSubmitCount": submit_counts.get(user_id, 0),
        "generatedQuestionAttemptCount": _to_int(attempts.get("attempt_count")),
        "averageTrainingScore": _round(attempts.get("average_score")),
        "lastActiveAt": last_active.get(user_id) or _iso(profile.get("computed_at")),
    }


def _weak_dimensions(profiles: list[dict[str, Any]]) -> list[dict[str, Any]]:
    result: list[dict[str, Any]] = []
    if not profiles:
        return result
    for dimension, label, field in DIMENSION_FIELDS:
        scores = [_to_float(row.get(field)) for row in profiles if row.get(field) is not None]
        if not scores:
            continue
        average = sum(scores) / len(scores)
        result.append(
            {
                "dimension": dimension,
                "label": label,
                "averageScore": round(average, 2),
                "studentCount": sum(1 for score in scores if score < 70),
            }
        )
    return sorted(result, key=lambda item: item["averageScore"])


def _recent_activities(cursor, users: dict[int, dict[str, Any]], limit: int = 8) -> list[dict[str, Any]]:
    cursor.execute(
        """
        SELECT user_id, event_type, event_time, module_id, task_id, question_id, source, payload_json
        FROM learning_event
        ORDER BY event_time DESC, id DESC
        LIMIT %(limit)s
        """,
        {"limit": max(1, min(limit, 20))},
    )
    activities: list[dict[str, Any]] = []
    for row in cursor.fetchall() or []:
        user_id = _to_int(row.get("user_id"))
        payload = _json_loads(row.get("payload_json"), {})
        summary = payload.get("summary") if isinstance(payload, dict) else None
        if not summary:
            summary = "完成学习事件记录"
        activities.append(
            {
                "userId": user_id,
                "username": _student_name(users.get(user_id), user_id),
                "eventType": str(row.get("event_type") or ""),
                "createdAt": _iso(row.get("event_time")),
                "summary": str(summary),
            }
        )
    return activities


def _question_tags(raw_ai: Any, fallback: Optional[str] = None) -> list[str]:
    data = _json_loads(raw_ai, {})
    for key in ("knowledgeTags", "knowledge_tags", "tags"):
        value = data.get(key) if isinstance(data, dict) else None
        if isinstance(value, list):
            return [str(item) for item in value if item]
        if isinstance(value, str) and value.strip():
            return [item.strip() for item in value.split(",") if item.strip()]
    return [fallback] if fallback else []


def _first_json_value(source: Any, keys: tuple[str, ...], default: Any = None) -> Any:
    data = _json_loads(source, {})
    if not isinstance(data, dict):
        return default
    for key in keys:
        value = data.get(key)
        if value not in (None, ""):
            return value
    return default


def read_teacher_dashboard(teacher_id: Optional[int] = None) -> dict[str, Any]:
    _ensure_teacher_source_schemas()
    with get_connection() as conn:
        with conn.cursor() as cursor:
            users = _fetch_users(cursor)
            classes = _fetch_classes(cursor)
            profiles = _fetch_latest_profiles(cursor)
            attempt_stats = _fetch_attempt_stats(cursor)
            submit_counts = _fetch_training_submit_counts(cursor)
            last_active = _fetch_last_active(cursor)

            profile_user_ids = {int(row["user_id"]) for row in profiles if row.get("user_id") is not None}
            class_ids = {
                _to_int(row.get("class_id"))
                for row in profiles
                if row.get("class_id") is not None
            } | set(classes.keys())
            active_users = {
                user_id
                for user_id, active_at in last_active.items()
                if active_at
            }

            cursor.execute("SELECT COUNT(*) AS count FROM generated_question")
            generated_question_count = _to_int((cursor.fetchone() or {}).get("count"))
            cursor.execute("SELECT COUNT(*) AS count, AVG(score) AS avg_score FROM generated_question_attempt")
            attempt_row = cursor.fetchone() or {}

            average_profile_score = (
                sum(_to_float(row.get("overall_score")) for row in profiles) / len(profiles)
                if profiles else 0
            )

            students = [
                _student_item(row, users, attempt_stats, submit_counts, last_active)
                for row in profiles
            ]
            top_students = sorted(students, key=lambda item: item["overallScore"], reverse=True)[:5]

            return {
                "success": True,
                "teacherId": teacher_id,
                "updatedAt": datetime.utcnow().isoformat() + "Z",
                "summary": {
                    "classCount": len([item for item in class_ids if item]),
                    "studentCount": len(users) or len(profile_user_ids),
                    "activeStudentCount": len(active_users),
                    "generatedQuestionCount": generated_question_count,
                    "attemptCount": _to_int(attempt_row.get("count")),
                    "averageProfileScore": round(average_profile_score, 2),
                    "averageTrainingScore": _round(attempt_row.get("avg_score")),
                },
                "weakDimensions": _weak_dimensions(profiles),
                "recentActivities": _recent_activities(cursor, users),
                "topStudents": [
                    {
                        "userId": item["userId"],
                        "username": item["nickname"] or item["username"],
                        "overallScore": item["overallScore"],
                        "attemptCount": item["generatedQuestionAttemptCount"],
                    }
                    for item in top_students
                ],
            }


def list_teacher_classes(teacher_id: Optional[int] = None) -> dict[str, Any]:
    _ensure_teacher_source_schemas()
    with get_connection() as conn:
        with conn.cursor() as cursor:
            users = _fetch_users(cursor)
            classes = _fetch_classes(cursor)
            profiles = _fetch_latest_profiles(cursor)
            attempt_stats = _fetch_attempt_stats(cursor)
            last_active = _fetch_last_active(cursor)

    by_class: dict[int, list[dict[str, Any]]] = {}
    for profile in profiles:
        class_id = _to_int(profile.get("class_id"))
        if class_id:
            by_class.setdefault(class_id, []).append(profile)

    user_count_by_class: dict[int, int] = {}
    active_count_by_class: dict[int, int] = {}
    training_sum_by_class: dict[int, list[float]] = {}
    last_active_by_class: dict[int, str] = {}
    for user_id, user in users.items():
        class_id = _to_int(user.get("class_id"))
        if class_id:
            user_count_by_class[class_id] = user_count_by_class.get(class_id, 0) + 1
            if last_active.get(user_id):
                active_count_by_class[class_id] = active_count_by_class.get(class_id, 0) + 1
                last_active_by_class[class_id] = max(last_active_by_class.get(class_id, ""), last_active[user_id])
            score = _to_float((attempt_stats.get(user_id) or {}).get("average_score"))
            if score:
                training_sum_by_class.setdefault(class_id, []).append(score)

    class_ids = set(classes.keys()) | set(by_class.keys()) | set(user_count_by_class.keys())
    items = []
    for class_id in sorted(class_ids):
        class_profiles = by_class.get(class_id, [])
        average_profile = (
            sum(_to_float(row.get("overall_score")) for row in class_profiles) / len(class_profiles)
            if class_profiles else 0
        )
        training_scores = training_sum_by_class.get(class_id, [])
        class_info = classes.get(class_id, {})
        items.append(
            {
                "classId": class_id,
                "className": str(class_info.get("class_name") or f"班级 {class_id}"),
                "studentCount": user_count_by_class.get(class_id, len(class_profiles)),
                "activeStudentCount": active_count_by_class.get(class_id, 0),
                "averageProfileScore": round(average_profile, 2),
                "averageTrainingScore": round(sum(training_scores) / len(training_scores), 2) if training_scores else 0,
                "lastActiveAt": last_active_by_class.get(class_id) or max((_iso(row.get("computed_at")) or "" for row in class_profiles), default=None),
            }
        )
    return {"success": True, "teacherId": teacher_id, "items": items}


def list_class_students(class_id: int) -> dict[str, Any]:
    _ensure_teacher_source_schemas()
    with get_connection() as conn:
        with conn.cursor() as cursor:
            users = _fetch_users(cursor)
            profiles = _fetch_latest_profiles(cursor, class_id=class_id)
            attempt_stats = _fetch_attempt_stats(cursor)
            submit_counts = _fetch_training_submit_counts(cursor)
            last_active = _fetch_last_active(cursor)

    user_ids_in_class = {
        user_id for user_id, user in users.items()
        if _to_int(user.get("class_id")) == class_id
    }
    profile_user_ids = {_to_int(row.get("user_id")) for row in profiles}
    missing_user_ids = user_ids_in_class - profile_user_ids
    for user_id in sorted(missing_user_ids):
        profiles.append({"user_id": user_id, "class_id": class_id})

    items = [
        _student_item(profile, users, attempt_stats, submit_counts, last_active)
        for profile in profiles
    ]
    items.sort(key=lambda item: item["overallScore"], reverse=True)
    return {"success": True, "classId": class_id, "items": items}


def get_student_profile_for_teacher(user_id: int) -> dict[str, Any]:
    _ensure_teacher_source_schemas()
    latest_profile = get_latest_student_profile(user_id)
    dashboard = get_profile_dashboard(user_id)
    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT
                    gqa.attempt_id,
                    gqa.generated_question_id,
                    gq.title,
                    gq.question_type,
                    gq.difficulty,
                    gqa.score,
                    gqa.is_correct,
                    gqa.submitted_at
                FROM generated_question_attempt gqa
                LEFT JOIN generated_question gq
                  ON gq.generated_question_id = gqa.generated_question_id
                WHERE gqa.user_id = %(user_id)s
                ORDER BY gqa.submitted_at DESC
                LIMIT 10
                """,
                {"user_id": user_id},
            )
            attempts = []
            for row in cursor.fetchall() or []:
                attempts.append(
                    {
                        "attemptId": row.get("attempt_id"),
                        "generatedQuestionId": row.get("generated_question_id"),
                        "title": row.get("title") or "个性化训练题",
                        "questionType": row.get("question_type"),
                        "difficulty": row.get("difficulty"),
                        "score": _round(row.get("score")),
                        "isCorrect": None if row.get("is_correct") is None else bool(row.get("is_correct")),
                        "submittedAt": _iso(row.get("submitted_at")),
                    }
                )

    recommendations = []
    if latest_profile:
        for item in _weak_dimensions([latest_profile])[:3]:
            recommendations.append(
                {
                    "dimension": item["dimension"],
                    "label": item["label"],
                    "summary": f"建议优先补强{item['label']}相关训练。",
                }
            )

    return {
        "success": True,
        "userId": user_id,
        "latestProfile": latest_profile,
        "dashboard": dashboard,
        "recentAttempts": attempts,
        "recommendations": recommendations,
    }


def list_generated_questions_for_teacher(
    *,
    teacher_id: Optional[int] = None,
    status: Optional[str] = None,
    page: int = 1,
    size: int = 20,
) -> dict[str, Any]:
    _ensure_teacher_source_schemas()
    page = max(1, page)
    size = max(1, min(size, 100))
    offset = (page - 1) * size

    with get_connection() as conn:
        with conn.cursor() as cursor:
            users = _fetch_users(cursor)
            cursor.execute("SELECT COUNT(*) AS total FROM generated_question")
            total = _to_int((cursor.fetchone() or {}).get("total"))
            cursor.execute(
                """
                SELECT
                    gq.*,
                    ts.user_id,
                    COUNT(gqa.attempt_id) AS attempt_count,
                    AVG(gqa.score) AS average_score
                FROM generated_question gq
                LEFT JOIN training_session ts
                  ON ts.training_session_id = gq.training_session_id
                LEFT JOIN generated_question_attempt gqa
                  ON gqa.generated_question_id = gq.generated_question_id
                GROUP BY gq.generated_question_id, ts.user_id
                ORDER BY gq.created_at DESC
                LIMIT %(limit)s OFFSET %(offset)s
                """,
                {"limit": size, "offset": offset},
            )
            rows = list(cursor.fetchall() or [])

    items = []
    for row in rows:
        raw_ai = _json_loads(row.get("raw_ai_json"), {})
        review_status = str(
            _json_field(raw_ai, "reviewStatus", default=None)
            or _json_field(raw_ai, "review_status", default=None)
            or "PENDING_REVIEW"
        )
        quality_score = _json_field(raw_ai, "qualityScore", default=None)
        if quality_score is None:
            quality_score = _json_field(raw_ai, "quality_score", default=None)
        user_id = _to_int(row.get("user_id"))
        user = users.get(user_id)
        item = {
            "generatedQuestionId": row.get("generated_question_id"),
            "userId": user_id,
            "username": _student_name(user, user_id) if user_id else "未知学生",
            "title": row.get("title") or "个性化训练题",
            "stem": row.get("stem") or "",
            "questionType": row.get("question_type"),
            "difficulty": row.get("difficulty"),
            "knowledgeTags": _question_tags(raw_ai),
            "qualityScore": _round(quality_score),
            "reviewStatus": review_status,
            "standardAnswer": row.get("standard_answer"),
            "referenceAnswer": row.get("reference_answer"),
            "explanation": row.get("explanation"),
            "teachingObjective": _first_json_value(raw_ai, ("teachingObjective", "teaching_objective", "objective")),
            "expectedSkill": _first_json_value(raw_ai, ("expectedSkill", "expected_skill", "skill")),
            "gradingRubric": _first_json_value(
                raw_ai,
                ("gradingRubric", "grading_rubric", "scoringRubric", "scoring_rubric"),
                default=_json_loads(row.get("scoring_rubric_json"), []),
            ),
            "attemptCount": _to_int(row.get("attempt_count")),
            "averageScore": _round(row.get("average_score")),
            "createdAt": _iso(row.get("created_at")),
        }
        if status and review_status.upper() != status.upper():
            continue
        items.append(item)

    return {
        "success": True,
        "teacherId": teacher_id,
        "items": items,
        "total": total if not status else len(items),
        "page": page,
        "size": size,
    }
