package com.campusone.repository;

import com.campusone.entity.StudyMaterial;
import com.campusone.entity.User;
import java.util.List;

public interface StudyMaterialRepositoryCustom {
    List<StudyMaterial> findVisible(Long deptId, Integer semester);

    void reassignUploadedBy(Long userId, User admin);
}
