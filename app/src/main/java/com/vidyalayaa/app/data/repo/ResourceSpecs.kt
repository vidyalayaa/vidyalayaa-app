package com.vidyalayaa.app.data.repo

enum class FieldType { TEXT, EMAIL, DATE, DATETIME, NUMBER, CHECKBOX, TEXTAREA, SELECT }

data class FieldSpec(
    val key: String,
    val label: String,
    val type: FieldType = FieldType.TEXT,
    val options: List<String> = emptyList(),
    val ref: String? = null,
    val optional: Boolean = false,
)

data class ColumnSpec(val key: String, val label: String)

data class ResourceSpec(
    val key: String,
    val title: String,
    val description: String,
    val permission: String,
    val writePermission: String? = null,
    val feature: String? = null,
    val columns: List<ColumnSpec>,
    val fields: List<FieldSpec>,
    val searchHint: String = "Search records",
    val filters: List<String> = emptyList(),
    val retirable: Boolean = false,
    val immutable: Boolean = false,
) {
    val canWrite: Boolean get() = writePermission != null
    val isRetirable: Boolean get() = retirable || key in RETIRABLE_RESOURCES
    val isImmutable: Boolean get() = immutable || key == "attendance_rule_versions"
}

val RETIRABLE_RESOURCES = setOf(
    "academic_sessions", "classes", "subjects", "exams", "assignments",
    "timetable_entries", "school_holidays", "announcements", "teacher_class_assignments",
)

private fun f(
    key: String,
    type: FieldType = FieldType.TEXT,
    label: String? = null,
    options: List<String> = emptyList(),
    ref: String? = null,
    optional: Boolean = false,
) = FieldSpec(key, label ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }, type, options, ref, optional)

private fun c(key: String, label: String? = null) =
    ColumnSpec(key, label ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() })

val RESOURCE_SPECS: Map<String, ResourceSpec> = listOf(
    ResourceSpec(
        "students", "Students", "Every learner. One connected school.",
        "students.read", "students.write",
        columns = listOf(c("student_code", "Code"), c("first_name", "First name"), c("last_name", "Last name"), c("status")),
        fields = listOf(
            f("student_code"), f("email", FieldType.EMAIL, optional = true),
            f("first_name"), f("last_name", optional = true), f("date_of_birth", FieldType.DATE, optional = true),
            f("gender", FieldType.SELECT, options = listOf("NOT_SPECIFIED", "MALE", "FEMALE", "OTHER")),
            f("status", FieldType.SELECT, options = listOf("ACTIVE", "TRANSFERRED", "GRADUATED", "WITHDRAWN")),
        ),
        searchHint = "Search by name or student code",
    ),
    ResourceSpec(
        "parents", "Parents & guardians", "The people behind every student.",
        "parents.read", "parents.write",
        columns = listOf(c("full_name"), c("email"), c("phone"), c("status")),
        fields = listOf(
            f("full_name"), f("email", FieldType.EMAIL, optional = true), f("phone", optional = true),
            f("status", FieldType.SELECT, options = listOf("ACTIVE", "INACTIVE")),
        ),
        searchHint = "Search parents by name, email or phone",
    ),
    ResourceSpec(
        "teachers", "School staff", "Teachers, principals and school administrators.",
        "teachers.read", "teachers.write",
        columns = listOf(c("staff_code", "Code"), c("full_name", "Name"), c("email"), c("staff_role", "Role"), c("status")),
        fields = listOf(
            f("staff_code"), f("email", FieldType.EMAIL, optional = true),
            f("staff_role", FieldType.SELECT, options = listOf("teacher", "principal", "school_admin", "finance_staff")),
            f("full_name"), f("status", FieldType.SELECT, options = listOf("ACTIVE", "INACTIVE")),
        ),
        searchHint = "Search staff by name or code",
    ),
    ResourceSpec(
        "academic_sessions", "Academic sessions", "Build the foundation for your school year.",
        "academics.read", "academics.write",
        columns = listOf(c("name"), c("starts_on", "Starts"), c("ends_on", "Ends"), c("is_current", "Current")),
        fields = listOf(
            f("name"), f("starts_on", FieldType.DATE), f("ends_on", FieldType.DATE),
            f("is_current", FieldType.CHECKBOX),
        ),
        searchHint = "Search sessions",
    ),
    ResourceSpec(
        "classes", "Classes & sections", "A little structure. A lot of possibility.",
        "academics.read", "academics.write",
        columns = listOf(c("grade"), c("section"), c("academic_session_id", "Session"), c("class_teacher_id", "Class teacher")),
        fields = listOf(
            f("academic_session_id", ref = "academic_sessions"), f("grade"), f("section"),
            f("class_teacher_id", ref = "teachers"),
        ),
        searchHint = "Search classes by grade or section",
        filters = listOf("academic_session_id"),
    ),
    ResourceSpec(
        "subjects", "Subjects", "Your curriculum, clearly organized.",
        "academics.read", "academics.write",
        columns = listOf(c("code"), c("name")),
        fields = listOf(f("code"), f("name")),
        searchHint = "Search subjects",
    ),
    ResourceSpec(
        "enrollments", "Enrollments", "Keep class membership and its history together.",
        "academics.read", "students.write",
        columns = listOf(c("student_id", "Student"), c("class_id", "Class"), c("roll_number", "Roll"), c("status")),
        fields = listOf(
            f("student_id", ref = "students"), f("class_id", ref = "classes"),
            f("academic_session_id", ref = "academic_sessions"), f("roll_number", optional = true),
            f("starts_on", FieldType.DATE), f("ends_on", FieldType.DATE, optional = true),
            f("status", FieldType.SELECT, options = listOf("ACTIVE", "ENDED")),
        ),
        filters = listOf("class_id", "academic_session_id"),
    ),
    ResourceSpec(
        "student_parents", "Family connections", "Control which guardians can access each student.",
        "parents.read", "parents.write",
        columns = listOf(c("student_id", "Student"), c("parent_id", "Parent"), c("relationship"), c("status")),
        fields = listOf(
            f("student_id", ref = "students"), f("parent_id", ref = "parents"),
            f("relationship", FieldType.SELECT, options = listOf("MOTHER", "FATHER", "GUARDIAN", "OTHER")),
            f("is_primary_contact", FieldType.CHECKBOX), f("can_receive_alerts", FieldType.CHECKBOX),
            f("status", FieldType.SELECT, options = listOf("ACTIVE", "REVOKED")),
        ),
        filters = listOf("student_id"),
    ),
    ResourceSpec(
        "teacher_class_assignments", "Teaching assignments", "The right teachers, classes and subjects.",
        "teachers.read", "teachers.write",
        columns = listOf(c("teacher_id", "Teacher"), c("class_id", "Class"), c("subject_id", "Subject"), c("starts_on", "From")),
        fields = listOf(
            f("teacher_id", ref = "teachers"), f("class_id", ref = "classes"), f("subject_id", ref = "subjects"),
            f("starts_on", FieldType.DATE), f("ends_on", FieldType.DATE, optional = true),
        ),
        filters = listOf("class_id", "teacher_id"),
    ),
    ResourceSpec(
        "exams", "Exams", "Make room for every achievement.",
        "marks.read", "assessments.write",
        columns = listOf(c("name"), c("assessment_kind", "Kind"), c("subject_id", "Subject"), c("exam_type", "Type"), c("max_score", "Max"), c("status")),
        fields = listOf(
            f("class_id", ref = "classes"),
            f("assessment_kind", FieldType.SELECT, options = listOf("OFFICIAL", "SUBJECT_TEST")),
            f("subject_id", ref = "subjects", optional = true), f("name"),
            f("exam_type", FieldType.SELECT, options = listOf("UNIT", "MIDTERM", "FINAL", "PRACTICAL")),
            f("starts_on", FieldType.DATE, optional = true), f("max_score", FieldType.NUMBER),
            f("status", FieldType.SELECT, options = listOf("DRAFT", "OPEN", "LOCKED", "PUBLISHED")),
        ),
        filters = listOf("class_id"),
    ),
    ResourceSpec(
        "marks", "Marks", "Thoughtful assessment. Clear progress.",
        "marks.read", "marks.write",
        columns = listOf(c("student_id", "Student"), c("exam_id", "Exam"), c("subject_id", "Subject"), c("score")),
        fields = listOf(
            f("exam_id", ref = "exams"), f("student_id", ref = "students"), f("subject_id", ref = "subjects"),
            f("score", FieldType.NUMBER), f("remarks", FieldType.TEXTAREA, optional = true),
        ),
        filters = listOf("exam_id", "student_id"),
    ),
    ResourceSpec(
        "assignments", "Homework & materials", "Keep learning moving beyond the classroom.",
        "assignments.read", "assignments.write", "assignments",
        columns = listOf(c("title"), c("kind"), c("class_id", "Class"), c("due_at", "Due")),
        fields = listOf(
            f("class_id", ref = "classes"), f("subject_id", ref = "subjects", optional = true),
            f("kind", FieldType.SELECT, options = listOf("HOMEWORK", "MATERIAL")), f("title"),
            f("body", FieldType.TEXTAREA, optional = true), f("assigned_on", FieldType.DATE, optional = true),
            f("instructions", FieldType.TEXTAREA, optional = true), f("reference_url", optional = true),
            f("due_at", FieldType.DATETIME, optional = true), f("storage_path", optional = true),
        ),
        filters = listOf("class_id"),
    ),
    ResourceSpec(
        "timetable_entries", "Timetable", "A rhythm that works for your school.",
        "timetable.read", "timetable.write", "timetable",
        columns = listOf(c("weekday"), c("starts_at", "Starts"), c("ends_at", "Ends"), c("class_id", "Class"), c("subject_id", "Subject"), c("room")),
        fields = listOf(
            f("class_id", ref = "classes"), f("subject_id", ref = "subjects"), f("teacher_id", ref = "teachers"),
            f("weekday", FieldType.NUMBER), f("starts_at", label = "Starts (HH:mm)"), f("ends_at", label = "Ends (HH:mm)"),
            f("room", optional = true),
        ),
        filters = listOf("class_id"),
    ),
    ResourceSpec(
        "school_holidays", "School calendar", "Plan for the days that matter.",
        "academics.read", "academics.write",
        columns = listOf(c("on_date", "Date"), c("kind"), c("label")),
        fields = listOf(
            f("on_date", FieldType.DATE),
            f("kind", FieldType.SELECT, options = listOf("HOLIDAY", "WEEKEND_OVERRIDE", "EXAM_DAY", "SHORT_DAY")),
            f("class_id", ref = "classes", optional = true), f("label", optional = true),
        ),
    ),
    ResourceSpec(
        "announcements", "Announcements", "Bring your school community up to date.",
        "announcements.read", "announcements.write",
        columns = listOf(c("title"), c("audience"), c("published_at", "Published")),
        fields = listOf(
            f("audience", FieldType.SELECT, options = listOf("SCHOOL", "CLASS", "PARENTS", "STAFF")),
            f("class_id", ref = "classes", optional = true), f("title"),
            f("body", FieldType.TEXTAREA), f("published_at", FieldType.DATETIME, optional = true),
        ),
    ),
    ResourceSpec(
        "fee_records", "Fee records", "Clear records. Fewer follow-ups.",
        "fees.read", "fees.write",
        columns = listOf(c("student_id", "Student"), c("fee_type", "Fee"), c("amount_due", "Due"), c("amount_paid", "Paid"), c("due_on", "Due date"), c("status")),
        fields = listOf(
            f("student_id", ref = "students"), f("academic_session_id", ref = "academic_sessions"),
            f("fee_type"), f("amount_due", FieldType.NUMBER), f("amount_paid", FieldType.NUMBER),
            f("currency"), f("due_on", FieldType.DATE),
            f("status", FieldType.SELECT, options = listOf("UNPAID", "PARTIAL", "PAID", "WAIVED")),
        ),
        filters = listOf("student_id", "academic_session_id", "status"),
    ),
    ResourceSpec(
        "nfc_cards", "NFC cards", "Issue, look up and deactivate student cards.",
        "cards.read", "cards.manage", "nfc_attendance",
        columns = listOf(c("student_id", "Student"), c("card_serial", "Serial"), c("card_uid", "Chip UID"), c("status"), c("issued_at", "Issued")),
        fields = listOf(
            f("student_id", ref = "students"), f("card_uid", label = "Chip UID"),
            f("status", FieldType.SELECT, options = listOf("ACTIVE", "BLOCKED", "LOST", "RETIRED")),
            f("blocked_reason", FieldType.TEXTAREA, optional = true),
        ),
    ),
    ResourceSpec(
        "device_locations", "Device locations", "Map every entrance, exit and classroom.",
        "devices.read", "devices.manage", "nfc_attendance",
        columns = listOf(c("name"), c("location_type", "Type"), c("is_active", "Active")),
        fields = listOf(
            f("name"), f("location_type", FieldType.SELECT, options = listOf("ENTRY", "EXIT", "BIDIRECTIONAL", "CLASSROOM")),
            f("class_id", ref = "classes", optional = true), f("campus_label", optional = true),
            f("is_active", FieldType.CHECKBOX),
        ),
    ),
    ResourceSpec(
        "attendance_rule_versions", "Attendance rules", "Your school's schedule, precisely defined.",
        "rules.read", "rules.manage", "nfc_attendance",
        columns = listOf(c("version_no", "Version"), c("day_type", "Day type"), c("effective_from", "From"), c("effective_to", "To")),
        fields = listOf(
            f("class_id", ref = "classes", optional = true),
            f("day_type", FieldType.SELECT, options = listOf("REGULAR", "EXAM", "SHORT_DAY")),
            f("version_no", FieldType.NUMBER), f("effective_from", FieldType.DATE),
            f("effective_to", FieldType.DATE, optional = true), f("rules", FieldType.TEXTAREA),
        ),
    ),
    ResourceSpec(
        "notification_preferences", "Notification preferences", "Choose how your school reaches you.",
        "notifications.preferences", "notifications.preferences",
        columns = listOf(c("kind"), c("channel"), c("enabled"), c("quiet_start", "Quiet from"), c("quiet_end", "Quiet to")),
        fields = listOf(
            f("parent_id", ref = "parents"), f("kind"),
            f("channel", FieldType.SELECT, options = listOf("PUSH", "EMAIL", "SMS")),
            f("enabled", FieldType.CHECKBOX), f("quiet_start", optional = true), f("quiet_end", optional = true),
        ),
    ),
).associateBy { it.key }

val RESOURCE_ORDER = listOf(
    "students", "parents", "student_parents", "teachers", "teacher_class_assignments",
    "academic_sessions", "classes", "subjects", "enrollments", "exams", "marks",
    "assignments", "timetable_entries", "school_holidays", "announcements",
    "fee_records", "nfc_cards", "device_locations", "attendance_rule_versions",
    "notification_preferences",
)
