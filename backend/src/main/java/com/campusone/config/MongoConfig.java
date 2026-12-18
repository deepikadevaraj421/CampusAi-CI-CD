package com.campusone.config;

import com.campusone.entity.AccountCreationHistory;
import com.campusone.entity.AdminActivityLog;
import com.campusone.entity.Announcement;
import com.campusone.entity.Arrear;
import com.campusone.entity.Attendance;
import com.campusone.entity.CampusEvent;
import com.campusone.entity.Department;
import com.campusone.entity.HackathonAchievement;
import com.campusone.entity.InternalMark;
import com.campusone.entity.RefreshToken;
import com.campusone.entity.SemesterMark;
import com.campusone.entity.StaffClassAssignment;
import com.campusone.entity.StaffDepartmentAccess;
import com.campusone.entity.StaffProfile;
import com.campusone.entity.StaffSubjectAssignment;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.StudyMaterial;
import com.campusone.entity.Subject;
import com.campusone.entity.TimetableEntry;
import com.campusone.entity.User;
import com.campusone.service.SequenceGeneratorService;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;

@Configuration
public class MongoConfig {

    public MongoConfig(
            @Value("${spring.data.mongodb.uri:}") String mongoUri,
            @Value("${spring.data.mongodb.database:}") String mongoDatabase) {
        if (mongoUri == null || mongoUri.isBlank()) {
            throw new IllegalStateException(
                    "MONGODB_URI environment variable must be set (e.g. mongodb+srv://<user>:<password>@<cluster>/<db>). Copy .env.example to .env and configure MongoDB Atlas.");
        }
        if (mongoDatabase == null || mongoDatabase.isBlank()) {
            throw new IllegalStateException(
                    "MONGODB_DATABASE environment variable must be set (e.g. campusone_ai).");
        }
    }

    @Bean
    public MongoCustomConversions mongoCustomConversions() {
        return new MongoCustomConversions(List.of(
                new LocalTimeToStringConverter(),
                new StringToLocalTimeConverter()
        ));
    }

    @WritingConverter
    static class LocalTimeToStringConverter implements Converter<LocalTime, String> {
        private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

        @Override
        public String convert(LocalTime source) {
            return source == null ? null : source.format(FMT);
        }
    }

    @ReadingConverter
    static class StringToLocalTimeConverter implements Converter<String, LocalTime> {
        @Override
        public LocalTime convert(String source) {
            return source == null || source.isBlank() ? null : LocalTime.parse(source);
        }
    }

    @Bean
    public BeforeConvertCallback<Object> entityIdAndRefSyncCallback(SequenceGeneratorService seq) {
        return (entity, collection) -> {
            if (entity instanceof User u) {
                if (u.getId() == null) u.setId(seq.nextId(collection));
                u.setDepartmentId(u.getDepartment() != null ? u.getDepartment().getId() : u.getDepartmentId());
                if (u.getCreatedAt() == null) u.setCreatedAt(Instant.now());
                u.setUpdatedAt(Instant.now());
            } else if (entity instanceof Department d) {
                if (d.getId() == null) d.setId(seq.nextId(collection));
                if (d.getCreatedAt() == null) d.setCreatedAt(Instant.now());
            } else if (entity instanceof StudentProfile sp) {
                if (sp.getUser() != null) sp.setUserId(sp.getUser().getId());
                sp.setUpdatedAt(Instant.now());
            } else if (entity instanceof StaffProfile sp) {
                if (sp.getUser() != null) sp.setUserId(sp.getUser().getId());
                sp.setUpdatedAt(Instant.now());
            } else if (entity instanceof Subject s) {
                if (s.getId() == null) s.setId(seq.nextId(collection));
                s.setDepartmentId(s.getDepartment() != null ? s.getDepartment().getId() : s.getDepartmentId());
            } else if (entity instanceof StaffDepartmentAccess a) {
                if (a.getId() == null) a.setId(seq.nextId(collection));
                a.setStaffId(a.getStaff() != null ? a.getStaff().getId() : a.getStaffId());
                a.setDepartmentId(a.getDepartment() != null ? a.getDepartment().getId() : a.getDepartmentId());
                a.setGrantedById(a.getGrantedBy() != null ? a.getGrantedBy().getId() : null);
            } else if (entity instanceof StaffClassAssignment a) {
                if (a.getId() == null) a.setId(seq.nextId(collection));
                a.setStaffId(a.getStaff() != null ? a.getStaff().getId() : a.getStaffId());
                a.setDepartmentId(a.getDepartment() != null ? a.getDepartment().getId() : a.getDepartmentId());
            } else if (entity instanceof StaffSubjectAssignment a) {
                if (a.getId() == null) a.setId(seq.nextId(collection));
                a.setStaffId(a.getStaff() != null ? a.getStaff().getId() : a.getStaffId());
                a.setSubjectId(a.getSubject() != null ? a.getSubject().getId() : a.getSubjectId());
            } else if (entity instanceof Attendance a) {
                if (a.getId() == null) a.setId(seq.nextId(collection));
                a.setStudentId(a.getStudent() != null ? a.getStudent().getId() : a.getStudentId());
                a.setSubjectId(a.getSubject() != null ? a.getSubject().getId() : null);
                a.setMarkedById(a.getMarkedBy() != null ? a.getMarkedBy().getId() : null);
                if (a.getCreatedAt() == null) a.setCreatedAt(Instant.now());
                a.setUpdatedAt(Instant.now());
            } else if (entity instanceof InternalMark m) {
                if (m.getId() == null) m.setId(seq.nextId(collection));
                m.setStudentId(m.getStudent() != null ? m.getStudent().getId() : m.getStudentId());
                m.setSubjectId(m.getSubject() != null ? m.getSubject().getId() : m.getSubjectId());
                m.setUpdatedById(m.getUpdatedBy() != null ? m.getUpdatedBy().getId() : null);
                if (m.getCreatedAt() == null) m.setCreatedAt(Instant.now());
                m.setUpdatedAt(Instant.now());
            } else if (entity instanceof SemesterMark m) {
                if (m.getId() == null) m.setId(seq.nextId(collection));
                m.setStudentId(m.getStudent() != null ? m.getStudent().getId() : m.getStudentId());
                m.setSubjectId(m.getSubject() != null ? m.getSubject().getId() : m.getSubjectId());
                m.setUpdatedById(m.getUpdatedBy() != null ? m.getUpdatedBy().getId() : null);
                if (m.getCreatedAt() == null) m.setCreatedAt(Instant.now());
                m.setUpdatedAt(Instant.now());
            } else if (entity instanceof Arrear a) {
                if (a.getId() == null) a.setId(seq.nextId(collection));
                a.setStudentId(a.getStudent() != null ? a.getStudent().getId() : a.getStudentId());
                a.setSubjectId(a.getSubject() != null ? a.getSubject().getId() : a.getSubjectId());
                if (a.getCreatedAt() == null) a.setCreatedAt(Instant.now());
            } else if (entity instanceof TimetableEntry t) {
                if (t.getId() == null) t.setId(seq.nextId(collection));
                t.setDepartmentId(t.getDepartment() != null ? t.getDepartment().getId() : t.getDepartmentId());
                t.setSubjectId(t.getSubject() != null ? t.getSubject().getId() : t.getSubjectId());
                t.setFacultyId(t.getFaculty() != null ? t.getFaculty().getId() : null);
                t.setSubstituteFacultyId(t.getSubstituteFaculty() != null ? t.getSubstituteFaculty().getId() : null);
            } else if (entity instanceof StudyMaterial m) {
                if (m.getId() == null) m.setId(seq.nextId(collection));
                m.setDepartmentId(m.getDepartment() != null ? m.getDepartment().getId() : m.getDepartmentId());
                m.setSubjectId(m.getSubject() != null ? m.getSubject().getId() : null);
                m.setUploadedById(m.getUploadedBy() != null ? m.getUploadedBy().getId() : m.getUploadedById());
                if (m.getCreatedAt() == null) m.setCreatedAt(Instant.now());
            } else if (entity instanceof Announcement a) {
                if (a.getId() == null) a.setId(seq.nextId(collection));
                a.setDepartmentId(a.getDepartment() != null ? a.getDepartment().getId() : null);
                a.setPublishedById(a.getPublishedBy() != null ? a.getPublishedBy().getId() : a.getPublishedById());
                if (a.getPublishedAt() == null) a.setPublishedAt(Instant.now());
                if (a.getCreatedAt() == null) a.setCreatedAt(Instant.now());
            } else if (entity instanceof CampusEvent e) {
                if (e.getId() == null) e.setId(seq.nextId(collection));
                e.setDepartmentId(e.getDepartment() != null ? e.getDepartment().getId() : null);
                e.setCreatedById(e.getCreatedBy() != null ? e.getCreatedBy().getId() : null);
                if (e.getCreatedAt() == null) e.setCreatedAt(Instant.now());
            } else if (entity instanceof HackathonAchievement h) {
                if (h.getId() == null) h.setId(seq.nextId(collection));
                h.setStudentId(h.getStudent() != null ? h.getStudent().getId() : h.getStudentId());
                if (h.getCreatedAt() == null) h.setCreatedAt(Instant.now());
            } else if (entity instanceof StudentSkill s) {
                if (s.getId() == null) s.setId(seq.nextId(collection));
                s.setStudentId(s.getStudent() != null ? s.getStudent().getId() : s.getStudentId());
            } else if (entity instanceof RefreshToken r) {
                if (r.getId() == null) r.setId(seq.nextId(collection));
                r.setUserId(r.getUser() != null ? r.getUser().getId() : r.getUserId());
            } else if (entity instanceof AccountCreationHistory h) {
                if (h.getId() == null) h.setId(seq.nextId(collection));
                if (h.getCreatedAt() == null) h.setCreatedAt(Instant.now());
            } else if (entity instanceof AdminActivityLog l) {
                if (l.getId() == null) l.setId(seq.nextId(collection));
                if (l.getCreatedAt() == null) l.setCreatedAt(Instant.now());
            }
            return entity;
        };
    }
}
