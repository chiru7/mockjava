package org.example;

import java.util.List;

public interface UserRepository {
    User findById(String id);
    List<User> findAll();
    void save(User user);
}
