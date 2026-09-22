package practice;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static java.util.Collections.singletonList;

public class FortuneCookieControllerTest {
    private static FortuneCookieController goodFactoryController;
    private static FortuneCookieController badFactoryController;

    private static FortuneCookieController create(boolean isPositive) {
        FortuneConfig config = new FortuneConfig(isPositive);
        FortuneCookieFactory factory = new FortuneCookieFactory(config,
                singletonList("positive"),
                singletonList("negative"));
        return new FortuneCookieController(factory);
    }

    @BeforeAll
    static void setUp() {
        goodFactoryController = create(true);
        badFactoryController = create(false);
    }

    @Test
    void shouldReturnPositiveFortune() {
        FortuneCookie cookie = goodFactoryController.tellFortune();
        Assertions.assertEquals("positive", cookie.getFortuneText());
    }

    @Test
    void shouldReturnNegativeFortune() {
        FortuneCookie cookie = badFactoryController.tellFortune();
        Assertions.assertEquals("negative", cookie.getFortuneText());
    }
}