package com.campusone.service;

import com.campusone.dto.StaffProfileUpdateRequest;
import com.campusone.entity.Role;
import com.campusone.entity.StaffProfile;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.StaffProfileRepository;
import com.campusone.repository.UserRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffProfileService {
    private final StaffProfileRepository profileRepository;
    private final UserRepository userRepository;

    public Map<String, Object> getProfile(User staff) {
        if (staff.getRole() != Role.STAFF && staff.getRole() != Role.HOD) {
            throw ApiException.unauthorized("Not a staff account");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", staff.getName());
        out.put("email", staff.getEmail());
        out.put("departmentName", staff.getDepartment() != null ? staff.getDepartment().getName() : null);
        out.put("departmentCode", staff.getDepartment() != null ? staff.getDepartment().getCode() : null);
        StaffProfile p = profileRepository.findByUserId(staff.getId()).orElse(null);
        if (p != null) {
            out.put("phone", p.getPhone());
            out.put("designation", p.getDesignation());
            out.put("staffId", p.getStaffId());
            out.put("qualification", p.getQualification());
            out.put("experienceYears", p.getExperienceYears());
        }
        return out;
    }

    public Map<String, Object> updateProfile(User staff, StaffProfileUpdateRequest req) {
        if (staff.getRole() != Role.STAFF && staff.getRole() != Role.HOD) {
            throw ApiException.unauthorized("Not a staff account");
        }
        User managed = userRepository.findById(staff.getId()).orElse(staff);
        StaffProfile p = profileRepository.findByUserId(staff.getId())
                .orElseGet(() -> StaffProfile.builder().user(managed).userId(managed.getId()).build());
        if (req.getPhone() != null) p.setPhone(req.getPhone());
        if (req.getDesignation() != null) p.setDesignation(req.getDesignation());
        if (req.getStaffId() != null) p.setStaffId(req.getStaffId());
        if (req.getQualification() != null) p.setQualification(req.getQualification());
        if (req.getExperienceYears() != null) p.setExperienceYears(req.getExperienceYears());
        profileRepository.save(p);
        return getProfile(staff);
    }
}
