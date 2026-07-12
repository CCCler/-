package com.hd.lab.system.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RbacEntityContractTest {

    @Test
    void roleCarriesSystemProtectionAndSortOrder() {
        SysRole role = new SysRole();
        role.setSortOrder(20);
        role.setSystem(true);

        assertThat(role.getSortOrder()).isEqualTo(20);
        assertThat(role.isSystem()).isTrue();
    }

    @Test
    void permissionCarriesSystemProtectionFlag() {
        SysPermission permission = new SysPermission();
        permission.setSystem(true);

        assertThat(permission.isSystem()).isTrue();
    }
}
