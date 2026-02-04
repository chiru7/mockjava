package org.example;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Method;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * 旧 PowerMock の機能を Mockito 5.x で実現するサンプル。
 *
 * Mockito 5.x では以下が標準で可能:
 * - MockedStatic: static メソッドのモック化（旧 PowerMock.mockStatic）
 * - MockedConstruction: コンストラクタのモック化（旧 PowerMock.whenNew）
 * - リフレクション: private メソッドのテスト（旧 PowerMock.Whitebox）
 */
public class UserServicePowerMockTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        userService = new UserService(userRepository);
    }

    // ========================================
    // 1. static メソッドのモック化 (MockedStatic)
    // ========================================

    @Test
    public void registerUser_staticメソッドをモック化して日付を固定() {
        try (MockedStatic<DateUtils> mockedDateUtils = mockStatic(DateUtils.class);
             MockedConstruction<Age> mockedAge = mockConstruction(Age.class, (mock, context) ->
                     when(mock.getYears()).thenReturn(1000))) {

            // Arrange
            mockedDateUtils.when(DateUtils::today).thenReturn("2025-12-25");
            when(userRepository.findById("U010")).thenReturn(null);

            // Act
            User user = userService.registerUser("U010", "山田太郎");

            // Assert
            assertEquals("2025-12-25", user.getRegisteredAt());
            assertEquals("U010", user.getId());
            assertEquals("山田太郎", user.getName());
            assertEquals("1000", user.valueOfAge());

            // static メソッドの呼び出しを検証
            mockedDateUtils.verify(DateUtils::today, times(1));
        }
    }

    @Test
    public void registerUser_週末判定をモック化() {
        try (MockedStatic<DateUtils> mockedDateUtils = mockStatic(DateUtils.class)) {
            mockedDateUtils.when(DateUtils::today).thenReturn("2025-06-14");
            mockedDateUtils.when(DateUtils::isWeekend).thenReturn(true);

            assertTrue(DateUtils.isWeekend());
            assertEquals("2025-06-14", DateUtils.today());
        }
    }

    // ========================================
    // 2. private メソッドの直接テスト（リフレクション）
    // ========================================

    @Test
    public void formatDisplayName_privateメソッドを直接テスト() throws Exception {
        User user = new User("U001", "田中太郎", "2025-01-01");

        // リフレクションで private メソッドを呼び出し
        Method method = UserService.class.getDeclaredMethod("formatDisplayName", User.class);
        method.setAccessible(true);
        String result = (String) method.invoke(userService, user);

        assertEquals("田中太郎 (U001)", result);
    }

    @Test
    public void formatDisplayName_別のユーザーでテスト() throws Exception {
        User user = new User("U999", "テストユーザー", "2025-06-01");

        Method method = UserService.class.getDeclaredMethod("formatDisplayName", User.class);
        method.setAccessible(true);
        String result = (String) method.invoke(userService, user);

        assertEquals("テストユーザー (U999)", result);
    }

    // ========================================
    // 3. private メソッドのスパイ（一部モック化）
    // ========================================

    @Test
    public void getUserDisplayName_privateメソッドをスパイ() throws Exception {
        // Arrange
        User user = new User("U001", "田中太郎", "2025-01-01");
        when(userRepository.findById("U001")).thenReturn(user);

        // UserService をスパイ化し、private メソッドの戻り値を差し替え
        UserService spyService = spy(userService);
        doReturn("カスタム表示名")
                .when(spyService).getUserDisplayName("U001");

        // Act
        String result = spyService.getUserDisplayName("U001");

        // Assert
        assertEquals("カスタム表示名", result);
    }

    // ========================================
    // 4. コンストラクタのモック化 (MockedConstruction)
    // ========================================

    @Test
    public void registerUser_Userコンストラクタをモック化() {
        try (MockedStatic<DateUtils> mockedDateUtils = mockStatic(DateUtils.class);
             MockedConstruction<User> mockedUser = mockConstruction(User.class, (mock, context) -> {
                 when(mock.getId()).thenReturn("U020");
                 when(mock.getName()).thenReturn("モックユーザー");
                 when(mock.getRegisteredAt()).thenReturn("2025-07-01");
             })) {

            // Arrange
            mockedDateUtils.when(DateUtils::today).thenReturn("2025-07-01");
            when(userRepository.findById("U020")).thenReturn(null);

            // Act
            User result = userService.registerUser("U020", "高橋次郎");

            // Assert: コンストラクタがモック化されたため、モック値が返る
            assertEquals("モックユーザー", result.getName());
            assertEquals("U020", result.getId());

            // コンストラクタが1回呼ばれたことを検証
            assertEquals(1, mockedUser.constructed().size());
        }
    }

    // ========================================
    // 5. static メソッドの部分モック（spy 相当）
    // ========================================

    @Test
    public void staticメソッドの部分モック_todayだけモック化() {
        // Mockito 5.x では mockStatic で特定メソッドだけ差し替え可能
        try (MockedStatic<DateUtils> mockedDateUtils = mockStatic(DateUtils.class, CALLS_REAL_METHODS)) {
            // today() だけモック化し、isWeekend() は実際の実装を使う
            mockedDateUtils.when(DateUtils::today).thenReturn("2025-03-15");

            assertEquals("2025-03-15", DateUtils.today());
            // isWeekend() は実際のロジックが動く
            DateUtils.isWeekend();
        }
    }
}
