package entity;

import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@ToString
@Entity
@Table(name = "user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Integer id;
    private String user_name;
    private String email;
    private String password;
    private String user_type;

    public User(int id, String user_name, String email, String password, String user_type) {
        this.id = id;
        this.user_name = user_name;
        this.email = email;
        this.password = password;
        this.user_type = user_type;
    }
}
