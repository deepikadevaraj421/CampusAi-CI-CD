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
@Document(collection = "subjects")
@CompoundIndex(name = "dept_sem_idx", def = "{'departmentId': 1, 'semester': 1}")
public class Subject {
    @Id
    private Long id;

    @Indexed
    private String code;

    private String name;

    @Indexed
    private Long departmentId;

    @DocumentReference(lazy = false)
    private Department department;

    private Integer semester;

    @Builder.Default
    private boolean active = true;

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }
}
