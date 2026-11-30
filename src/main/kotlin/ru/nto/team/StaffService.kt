package ru.nto.team

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class StaffService(private val staffRepository: StaffRepository) {
    @Transactional(readOnly = true)
    fun profile(code: String): ProfileDto {
        val staff = StaffLookup.find(staffRepository, code)
        return ProfileDto(staff.fullName)
    }
}
