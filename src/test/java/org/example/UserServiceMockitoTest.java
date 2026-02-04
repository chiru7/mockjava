package org.example;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Mockito を使ったテストのサンプル。
 *
 * 主なテスト観点:
 * - @Mock によるモック生成
 * - when(...).thenReturn(...) によるスタブ設定
 * - verify(...) による呼び出し検証
 * - ArgumentCaptor による引数キャプチャ
 * - doThrow(...) による例外スタブ
 * - spy によるパーシャルモック
 */
@RunWith(MockitoJUnitRunner.class)
public class UserServiceMockitoTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User testUser;

    @Before
    public void setUp() {
        testUser = new User("U001", "田中太郎", "2025-01-01");
    }

    // ========================================
    // 1. 基本的な when / thenReturn
    // ========================================

    @Test
    public void getUserDisplayName_正常取得() {
        // Arrange: モックの振る舞いを定義
        when(userRepository.findById("U001")).thenReturn(testUser);

        // Act
        String displayName = userService.getUserDisplayName("U001");

        // Assert
        assertEquals("田中太郎 (U001)", displayName);
    }

    @Test(expected = IllegalArgumentException.class)
    public void getUserDisplayName_ユーザー未存在で例外() {
        // Arrange: null を返すように設定
        when(userRepository.findById("U999")).thenReturn(null);

        // Act: 例外が発生するはず
        userService.getUserDisplayName("U999");
    }

    // ========================================
    // 2. verify による呼び出し検証
    // ========================================

    @Test
    public void getUserDisplayName_リポジトリが1回呼ばれること() {
        when(userRepository.findById("U001")).thenReturn(testUser);

        userService.getUserDisplayName("U001");

        // findById が正確に1回、引数 "U001" で呼ばれたことを検証
        verify(userRepository, times(1)).findById("U001");
        // save は呼ばれていないことを検証
        verify(userRepository, never()).save(any(User.class));
    }

    // ========================================
    // 3. ArgumentCaptor による引数キャプチャ
    // ========================================

    @Test
    public void registerUser_保存されるUserの内容を検証() {

        try (MockedConstruction<Age> mocked =
                     mockConstruction(Age.class, (mock, context) -> {
                         Mockito.when(mock.getYears()).thenReturn(777);
                     }); // 1-1
        ) {

            // Arrange: findById は null（未登録）を返す
            when(userRepository.findById("U002")).thenReturn(null);

            // Act
            userService.registerUser("U002", "佐藤花子");

            // Assert: save に渡された引数をキャプチャ
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());

            User savedUser = captor.getValue();
            assertEquals("U002", savedUser.getId());
            assertEquals("佐藤花子", savedUser.getName());
            assertNotNull(savedUser.getRegisteredAt());
            assertEquals("999", savedUser.valueOfAge());

        }
    }

    @Test(expected = IllegalStateException.class)
    public void registerUser_既存ユーザーで例外() {
        when(userRepository.findById("U001")).thenReturn(testUser);

        userService.registerUser("U001", "田中太郎");
    }

    // ========================================
    // 4. コレクションを返すスタブ
    // ========================================

    @Test
    public void getAllUserNames_複数ユーザー() {
        List<User> users = Arrays.asList(
                new User("U001", "田中太郎", "2025-01-01"),
                new User("U002", "佐藤花子", "2025-01-02"),
                new User("U003", "鈴木一郎", "2025-01-03")
        );
        when(userRepository.findAll()).thenReturn(users);

        List<String> names = userService.getAllUserNames();

        assertEquals(3, names.size());
        assertEquals("田中太郎", names.get(0));
        assertEquals("佐藤花子", names.get(1));
        assertEquals("鈴木一郎", names.get(2));
    }

    @Test
    public void getAllUserNames_ユーザーなし() {
        when(userRepository.findAll()).thenReturn(Collections.emptyList());

        List<String> names = userService.getAllUserNames();

        assertTrue(names.isEmpty());
    }

    // ========================================
    // 5. doThrow による例外スタブ（void メソッド）
    // ========================================

    @Test(expected = RuntimeException.class)
    public void registerUser_保存時に例外が発生() {
        when(userRepository.findById("U003")).thenReturn(null);
        doThrow(new RuntimeException("DB connection error"))
                .when(userRepository).save(any(User.class));

        userService.registerUser("U003", "鈴木一郎");
    }

    // ========================================
    // 6. spy（パーシャルモック）の例
    // ========================================

    @Test
    public void spy_UserServiceをスパイ() {
        // 実オブジェクトをスパイ化（メソッド呼び出しは実際の実装が動く）
        UserService spyService = spy(userService);

        // 実際の getAllUserNames は動作する
        when(userRepository.findAll()).thenReturn(Arrays.asList(
                new User("U001", "田中太郎", "2025-01-01")
        ));
        List<String> names = spyService.getAllUserNames();
        assertEquals(1, names.size());
        assertEquals("田中太郎", names.get(0));

        // getUserDisplayName だけスタブで上書き
        doReturn("スタブ表示名").when(spyService).getUserDisplayName("U001");
        assertEquals("スタブ表示名", spyService.getUserDisplayName("U001"));

        // getAllUserNames の呼び出し回数を検証
        verify(spyService, times(1)).getAllUserNames();
    }
}