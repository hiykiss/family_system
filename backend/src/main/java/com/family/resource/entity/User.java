package com.family.resource.entity;
import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "username", unique = true, nullable = false, length = 50)
    private String username;

    @Column(name = "password", nullable = false, length = 100)
    private String password;

    @Column(name = "nickname", nullable = false, length = 50)
    private String nickname;

    @Column(name = "created_at", length = 20)
    private String createdAt;

    // 构造方法
    public User() {}

    public User(String username, String password, String nickname) {
        this.username = username;
        this.password = password;
        this.nickname = nickname;
    }

    // 全参数构造方法（建议添加）
    public User(Integer id, String username, String password, String nickname, String createdAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        this.createdAt = createdAt;
    }

    // Getter和Setter
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    // toString方法（重要：用于日志和调试）
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", nickname='" + nickname + '\'' +
                ", createdAt='" + createdAt + '\'' +
                '}';
    }

    // equals方法（重要：用于对象比较）
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) &&
                Objects.equals(username, user.username);
    }

    // hashCode方法（重要：用于HashMap、HashSet等集合）
    @Override
    public int hashCode() {
        return Objects.hash(id, username);
    }

    // 业务方法：用于创建时间的便捷设置
    public void setCreatedAtNow() {
        this.createdAt = java.time.LocalDateTime.now().toString();
    }

    // 业务方法：密码校验（示例）
    public boolean checkPassword(String inputPassword) {
        return this.password.equals(inputPassword);
    }

    // 业务方法：用户信息摘要
    public String getUserSummary() {
        return String.format("用户[%s]: %s (ID: %d)", username, nickname, id);
    }
}