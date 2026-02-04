package org.example;

import java.util.List;
import java.util.stream.Collectors;

public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * IDでユーザーを取得し、表示名を返す。
     */
    public String getUserDisplayName(String id) {
        User user = userRepository.findById(id);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + id);
        }
        return formatDisplayName(user);
    }

    /**
     * 新しいユーザーを登録する。登録日は現在日付が自動設定される。
     */
    public User registerUser(String id, String name) {
        User existing = userRepository.findById(id);
        if (existing != null) {
            throw new IllegalStateException("User already exists: " + id);
        }
        String today = DateUtils.today();
        User newUser = new User(id, name, today);
        userRepository.save(newUser);
        return newUser;
    }

    /**
     * 全ユーザーの名前一覧を取得する。
     */
    public List<String> getAllUserNames() {
        return userRepository.findAll().stream()
                .map(User::getName)
                .collect(Collectors.toList());
    }

    /**
     * privateメソッド — PowerMockでテスト対象にする例。
     */
    private String formatDisplayName(User user) {
        return user.getName() + " (" + user.getId() + ")";
    }
}
