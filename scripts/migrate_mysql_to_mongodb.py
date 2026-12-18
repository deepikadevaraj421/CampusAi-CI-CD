"""
Non-destructive MySQL -> MongoDB Atlas migration script for CampusOne-AI.

Reads existing rows from a MySQL campusone database (if present) and upserts
them into MongoDB Atlas collections using the exact document structure and Long
IDs expected by the Spring Data MongoDB backend, then updates the `counters`
collection so subsequent auto-generated IDs never collide.

Usage:
  pip install pymysql pymongo dnspython python-dotenv
  python scripts/migrate_mysql_to_mongodb.py --mysql-host localhost --mysql-port 3306 --mysql-user root --mysql-password <pwd> --mysql-db campusone
"""
import argparse
import os
from datetime import datetime, time, date
from dotenv import load_dotenv
import pymysql
from pymongo import MongoClient, UpdateOne

load_dotenv()


def to_iso_time(val):
    if val is None:
        return None
    if isinstance(val, time):
        return val.strftime("%H:%M:%S")
    s = str(val)
    if len(s) == 5:
        return s + ":00"
    return s


def to_dt(val):
    if val is None:
        return None
    if isinstance(val, datetime):
        return val
    if isinstance(val, date):
        return datetime(val.year, val.month, val.day)
    return val


def fetch_all(cur, query):
    cur.execute(query)
    cols = [d[0] for d in cur.description]
    return [dict(zip(cols, row)) for row in cur.fetchall()]


def upsert_collection(db, name, docs):
    if not docs:
        print(f"  [{name}] 0 rows (skipped)")
        return
    ops = [UpdateOne({"_id": d["_id"]}, {"$set": d}, upsert=True) for d in docs]
    res = db[name].bulk_write(ops, ordered=False)
    print(f"  [{name}] migrated {len(docs)} docs (upserted={res.upserted_count}, modified={res.modified_count})")
    max_id = max(d["_id"] for d in docs if isinstance(d.get("_id"), int))
    db["counters"].update_one({"_id": name}, {"$max": {"seq": max_id}}, upsert=True)


def main():
    parser = argparse.ArgumentParser(description="Migrate CampusOne MySQL data to MongoDB Atlas")
    parser.add_argument("--mysql-host", default=os.getenv("MYSQL_HOST", "localhost"))
    parser.add_argument("--mysql-port", type=int, default=int(os.getenv("MYSQL_PORT", "3306")))
    parser.add_argument("--mysql-user", default=os.getenv("MYSQL_USER", "root"))
    parser.add_argument("--mysql-password", default=os.getenv("MYSQL_PASSWORD", ""))
    parser.add_argument("--mysql-db", default=os.getenv("MYSQL_DB", "campusone"))
    parser.add_argument("--mongo-uri", default=os.getenv("MONGODB_URI"))
    parser.add_argument("--mongo-db", default=os.getenv("MONGODB_DATABASE", "college-management"))
    args = parser.parse_args()

    if not args.mongo_uri:
        raise SystemExit("MONGODB_URI is required (set in .env or --mongo-uri)")

    conn = pymysql.connect(
        host=args.mysql_host,
        port=args.mysql_port,
        user=args.mysql_user,
        password=args.mysql_password,
        database=args.mysql_db,
        cursorclass=pymysql.cursors.Cursor,
    )
    client = MongoClient(args.mongo_uri)
    db = client[args.mongo_db]

    try:
        with conn.cursor() as cur:
            # 1. Departments
            depts = fetch_all(cur, "SELECT * FROM departments")
            dept_docs = [{
                "_id": r["id"],
                "code": r["code"],
                "name": r["name"],
                "active": bool(r.get("active", True)),
                "createdAt": to_dt(r.get("created_at")),
                "hodId": r.get("hod_id"),
            } for r in depts]
            upsert_collection(db, "departments", dept_docs)

            # 2. Users
            users = fetch_all(cur, "SELECT * FROM users")
            user_docs = [{
                "_id": r["id"],
                "name": r["name"],
                "email": r["email"],
                "password": r["password"],
                "role": r["role"],
                "department": r.get("department_id"),
                "departmentId": r.get("department_id"),
                "admissionYear": r.get("admission_year"),
                "accountStatus": r.get("account_status", "ACTIVE"),
                "mustChangePassword": bool(r.get("must_change_password", False)),
                "initialPasswordEnc": r.get("initial_password_enc"),
                "credentialStatus": r.get("credential_status", "ACTIVE"),
                "createdAt": to_dt(r.get("created_at")),
                "updatedAt": to_dt(r.get("updated_at")),
            } for r in users]
            upsert_collection(db, "users", user_docs)

            # 3. Student Profiles
            sprofiles = fetch_all(cur, "SELECT * FROM student_profiles")
            upsert_collection(db, "student_profiles", [{
                "_id": r["id"],
                "user": r["user_id"],
                "userId": r["user_id"],
                "currentSemester": r.get("current_semester"),
                "section": r.get("section"),
                "rollNumber": r.get("roll_number"),
                "registerNumber": r.get("register_number"),
                "phone": r.get("phone"),
                "bio": r.get("bio"),
                "primaryDomain": r.get("primary_domain"),
                "secondaryDomain": r.get("secondary_domain"),
                "thirdDomain": r.get("third_domain"),
                "resumePath": r.get("resume_path"),
                "resumeFileName": r.get("resume_file_name"),
                "resumeUploadedAt": to_dt(r.get("resume_uploaded_at")),
                "leetcodeUsername": r.get("leetcode_username"),
                "leetcodeVerified": bool(r.get("leetcode_verified", False)),
                "leetcodeSolved": r.get("leetcode_solved"),
                "skillrackUsername": r.get("skillrack_username"),
                "skillrackVerified": bool(r.get("skillrack_verified", False)),
                "githubUrl": r.get("github_url"),
                "linkedinUrl": r.get("linkedin_url"),
                "updatedAt": to_dt(r.get("updated_at")),
            } for r in sprofiles])

            # 4. Staff Profiles
            stprofiles = fetch_all(cur, "SELECT * FROM staff_profiles")
            upsert_collection(db, "staff_profiles", [{
                "_id": r["id"],
                "user": r["user_id"],
                "userId": r["user_id"],
                "designation": r.get("designation"),
                "qualification": r.get("qualification"),
                "specialization": r.get("specialization"),
                "experienceYears": r.get("experience_years"),
                "phone": r.get("phone"),
                "officeLocation": r.get("office_location"),
                "bio": r.get("bio"),
                "updatedAt": to_dt(r.get("updated_at")),
            } for r in stprofiles])

            # 5. Subjects
            subjects = fetch_all(cur, "SELECT * FROM subjects")
            upsert_collection(db, "subjects", [{
                "_id": r["id"],
                "code": r["code"],
                "name": r["name"],
                "department": r["department_id"],
                "departmentId": r["department_id"],
                "semester": r["semester"],
                "active": bool(r.get("active", True)),
            } for r in subjects])

            # 6. Staff Department Access
            sda = fetch_all(cur, "SELECT * FROM staff_department_access")
            upsert_collection(db, "staff_department_access", [{
                "_id": r["id"],
                "staff": r["staff_id"],
                "staffId": r["staff_id"],
                "department": r["department_id"],
                "departmentId": r["department_id"],
                "grantedBy": r["granted_by"],
                "grantedById": r["granted_by"],
                "grantedAt": to_dt(r.get("granted_at")),
                "status": r.get("status", "ACTIVE"),
                "revokedAt": to_dt(r.get("revoked_at")),
            } for r in sda])

            # 7. Staff Class & Subject Assignments
            sca = fetch_all(cur, "SELECT * FROM staff_class_assignments")
            upsert_collection(db, "staff_class_assignments", [{
                "_id": r["id"],
                "staff": r["staff_id"],
                "staffId": r["staff_id"],
                "department": r["department_id"],
                "departmentId": r["department_id"],
                "semester": r["semester"],
                "section": r.get("section", "A"),
            } for r in sca])

            ssa = fetch_all(cur, "SELECT * FROM staff_subject_assignments")
            upsert_collection(db, "staff_subject_assignments", [{
                "_id": r["id"],
                "staff": r["staff_id"],
                "staffId": r["staff_id"],
                "subject": r["subject_id"],
                "subjectId": r["subject_id"],
                "semester": r["semester"],
                "section": r.get("section"),
            } for r in ssa])

            # 8. Attendance
            att = fetch_all(cur, "SELECT * FROM attendance")
            upsert_collection(db, "attendance", [{
                "_id": r["id"],
                "student": r["student_id"],
                "studentId": r["student_id"],
                "subject": r["subject_id"],
                "subjectId": r["subject_id"],
                "date": to_dt(r.get("date")),
                "period": r.get("period"),
                "status": r["status"],
                "semester": r.get("semester"),
                "academicYear": r.get("academic_year"),
                "markedBy": r.get("marked_by"),
                "markedById": r.get("marked_by"),
                "markedAt": to_dt(r.get("marked_at")),
            } for r in att])

            # 9. Internal Marks, Semester Marks, Arrears
            im = fetch_all(cur, "SELECT * FROM internal_marks")
            upsert_collection(db, "internal_marks", [{
                "_id": r["id"],
                "student": r["student_id"],
                "studentId": r["student_id"],
                "subject": r["subject_id"],
                "subjectId": r["subject_id"],
                "semester": r.get("semester"),
                "academicYear": r.get("academic_year"),
                "assessmentType": r["assessment_type"],
                "marks": float(r["marks"]),
                "maxMarks": float(r["max_marks"]),
                "enteredBy": r.get("entered_by"),
                "enteredById": r.get("entered_by"),
                "updatedAt": to_dt(r.get("updated_at")),
            } for r in im])

            sm = fetch_all(cur, "SELECT * FROM semester_marks")
            upsert_collection(db, "semester_marks", [{
                "_id": r["id"],
                "student": r["student_id"],
                "studentId": r["student_id"],
                "subject": r["subject_id"],
                "subjectId": r["subject_id"],
                "semester": r["semester"],
                "academicYear": r.get("academic_year"),
                "marks": float(r["marks"]),
                "maxMarks": float(r["max_marks"]),
                "grade": r.get("grade"),
                "status": r["status"],
                "enteredBy": r.get("entered_by"),
                "enteredById": r.get("entered_by"),
                "updatedAt": to_dt(r.get("updated_at")),
            } for r in sm])

            arr = fetch_all(cur, "SELECT * FROM arrears")
            upsert_collection(db, "arrears", [{
                "_id": r["id"],
                "student": r["student_id"],
                "studentId": r["student_id"],
                "subject": r["subject_id"],
                "subjectId": r["subject_id"],
                "semester": r["semester"],
                "attemptNumber": r.get("attempt_number", 1),
                "status": r.get("status", "ACTIVE"),
                "clearedAt": to_dt(r.get("cleared_at")),
            } for r in arr])

            # 10. Timetable
            tt = fetch_all(cur, "SELECT * FROM timetable_entries")
            upsert_collection(db, "timetable_entries", [{
                "_id": r["id"],
                "department": r["department_id"],
                "departmentId": r["department_id"],
                "semester": r["semester"],
                "section": r.get("section"),
                "dayOfWeek": r["day_of_week"],
                "startTime": to_iso_time(r["start_time"]),
                "endTime": to_iso_time(r["end_time"]),
                "subject": r["subject_id"],
                "subjectId": r["subject_id"],
                "faculty": r.get("faculty_id"),
                "facultyId": r.get("faculty_id"),
                "substituteFaculty": r.get("substitute_faculty_id"),
                "substituteFacultyId": r.get("substitute_faculty_id"),
                "period": r.get("period"),
                "classroom": r.get("classroom"),
            } for r in tt])

            # 11. Study Materials, Announcements, Events
            mats = fetch_all(cur, "SELECT * FROM study_materials")
            upsert_collection(db, "study_materials", [{
                "_id": r["id"],
                "title": r["title"],
                "description": r.get("description"),
                "department": r["department_id"],
                "departmentId": r["department_id"],
                "semester": r["semester"],
                "subject": r.get("subject_id"),
                "subjectId": r.get("subject_id"),
                "filePath": r["file_path"],
                "fileName": r["file_name"],
                "fileType": r.get("file_type"),
                "fileSize": r.get("file_size"),
                "uploadedBy": r["uploaded_by"],
                "uploadedById": r["uploaded_by"],
                "createdAt": to_dt(r.get("created_at")),
            } for r in mats])

            anns = fetch_all(cur, "SELECT * FROM announcements")
            upsert_collection(db, "announcements", [{
                "_id": r["id"],
                "title": r["title"],
                "content": r["content"],
                "department": r.get("department_id"),
                "departmentId": r.get("department_id"),
                "targetSemester": r.get("target_semester"),
                "priority": r.get("priority", "NORMAL"),
                "attachmentPath": r.get("attachment_path"),
                "attachmentName": r.get("attachment_name"),
                "publishedBy": r["published_by"],
                "publishedById": r["published_by"],
                "publishedAt": to_dt(r.get("published_at")),
            } for r in anns])

            evts = fetch_all(cur, "SELECT * FROM campus_events")
            upsert_collection(db, "campus_events", [{
                "_id": r["id"],
                "title": r["title"],
                "description": r.get("description"),
                "eventDate": to_dt(r["event_date"]),
                "venue": r.get("venue"),
                "department": r.get("department_id"),
                "departmentId": r.get("department_id"),
                "createdBy": r["created_by"],
                "createdById": r["created_by"],
                "createdAt": to_dt(r.get("created_at")),
            } for r in evts])

            # 12. Hackathons, Skills, History, Logs
            hacks = fetch_all(cur, "SELECT * FROM hackathon_achievements")
            upsert_collection(db, "hackathon_achievements", [{
                "_id": r["id"],
                "student": r["student_id"],
                "studentId": r["student_id"],
                "name": r["name"],
                "year": r.get("year"),
                "achievementType": r.get("achievement_type"),
                "projectTitle": r.get("project_title"),
                "certificatePath": r.get("certificate_path"),
                "createdAt": to_dt(r.get("created_at")),
            } for r in hacks])

            skills = fetch_all(cur, "SELECT * FROM student_skills")
            upsert_collection(db, "student_skills", [{
                "_id": r["id"],
                "student": r["student_id"],
                "studentId": r["student_id"],
                "skill": r["skill"],
            } for r in skills])

            hist = fetch_all(cur, "SELECT * FROM account_creation_history")
            upsert_collection(db, "account_creation_history", [{
                "_id": r["id"],
                "createdBy": r.get("created_by"),
                "source": r.get("source"),
                "generatedEmail": r.get("generated_email"),
                "role": r.get("role"),
                "departmentCode": r.get("department_code"),
                "status": r.get("status"),
                "failureReason": r.get("failure_reason"),
                "createdAt": to_dt(r.get("created_at")),
            } for r in hist])

            logs = fetch_all(cur, "SELECT * FROM admin_activity_logs")
            upsert_collection(db, "admin_activity_logs", [{
                "_id": r["id"],
                "adminEmail": r.get("admin_email"),
                "action": r.get("action"),
                "details": r.get("details"),
                "createdAt": to_dt(r.get("created_at")),
            } for r in logs])

        print("Migration complete.")
    finally:
        conn.close()
        client.close()


if __name__ == "__main__":
    main()
