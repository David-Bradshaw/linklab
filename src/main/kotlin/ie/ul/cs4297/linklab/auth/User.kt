package ie.ul.cs4297.linklab.auth

import jakarta.persistence.*

/**
 * A registered LinkLab user.
 * Week 7 — provided complete, do not modify.
 *
 * THINK ABOUT:
 *   - Why is password stored as a bcrypt hash rather than plain text?
 *     In Part A you will first store plain text deliberately, then fix it.
 *   - Why is role stored in the database rather than in the JWT?
 *     (Hint: what happens if you want to revoke admin access immediately?)
 *   - What is the difference between authentication (who are you?)
 *     and authorisation (what are you allowed to do)?
 */
@Entity
@Table(name = "users")
class User(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, unique = true, length = 50)
    val username: String,

    @Column(nullable = false)
    var password: String,

    @Column(nullable = false, length = 20)
    val role: String = "ROLE_USER"   // "ROLE_USER" or "ROLE_ADMIN"
)
