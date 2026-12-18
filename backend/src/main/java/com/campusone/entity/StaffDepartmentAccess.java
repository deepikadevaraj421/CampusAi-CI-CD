package com.campusone.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "staff_department_access")
@CompoundIndex(name = "staff_dept_unique_idx", def = "{'staffId': 1, 'departmentId': 1}", unique = true)
public class StaffDepartmentAccess {
    @Id
    private Long id;

    @Indexed
    private Long staffId;

    @DocumentReference(lazy = false)
    private User staff;

    @Indexed
    private Long departmentId;

    @DocumentReference(lazy = false)
    private Department department;

    @Indexed
    private Long grantedById;

    @DocumentReference(lazy = false)
    private User grantedBy;

    @Builder.Default
    private Status status = Status.ACTIVE;

    @Builder.Default
    private Instant grantedAt = Instant.now();

    private Instant revokedAt;

    public void setStaff(User staff) {
        this.staff = staff;
        this.staffId = staff != null ? staff.getId() : null;
    }

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }

    public void setGrantedBy(User grantedBy) {
        this.grantedBy = grantedBy;
        this.grantedById = grantedBy != null ? grantedBy.getId() : null;
    }

    public enum Status {
        ACTIVE,
        REVOKED
    }
}
