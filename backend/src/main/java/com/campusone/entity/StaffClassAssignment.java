package com.campusone.entity;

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
@Document(collection = "staff_class_assignments")
@CompoundIndex(name = "staff_class_unique_idx", def = "{'staffId': 1, 'departmentId': 1, 'semester': 1, 'section': 1}", unique = true)
public class StaffClassAssignment {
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

    private Integer semester;

    @Builder.Default
    private String section = "A";

    public void setStaff(User staff) {
        this.staff = staff;
        this.staffId = staff != null ? staff.getId() : null;
    }

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }
}
