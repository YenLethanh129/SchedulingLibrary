package com.scheduling.model;

import java.util.Objects;

/**
 * Đại diện cho một vai trò (role) trong cửa hàng.
 * Ví dụ: Thu ngân, Quản lý, Phục vụ, Bếp trưởng, Phụ bếp
 */
public class Role {
    private final String id;
    private final String name;
    private final int minDemand;  // Nhu cầu tối thiểu cho vai trò này

    public Role(String id, String name, int minDemand) {
        this.id = Objects.requireNonNull(id, "Role ID cannot be null");
        this.name = Objects.requireNonNull(name, "Role name cannot be null");
        this.minDemand = minDemand;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getMinDemand() {
        return minDemand;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Role role = (Role) o;
        return Objects.equals(id, role.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("Role{id='%s', name='%s', minDemand=%d}", id, name, minDemand);
    }
}
