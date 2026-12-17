package com.example.casosemestral.domain

import com.example.casosemestral.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Test

class UserRoleMapperTest {
    @Test
    fun `maps backend roles to app roles`() {
        assertEquals(UserRole.ADMIN_TEAM, UserRoleMapper.fromApi("STAFF"))
        assertEquals(UserRole.VOLUNTEER, UserRoleMapper.fromApi("VOLUNTEER"))
        assertEquals(UserRole.DONOR, UserRoleMapper.fromApi("DONOR"))
        assertEquals(UserRole.DONOR, UserRoleMapper.fromApi(null))
    }
}
