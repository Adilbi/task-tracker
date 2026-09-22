package practice;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static java.util.Collections.singletonList;

public class FortuneCookieFactoryTest {
    private FortuneCookieFactory factory;

    @BeforeEach
    void setUp() {
        FortuneConfig config = new FortuneConfig(true);
        factory = new FortuneCookieFactory(
                config,
                singletonList("positive"),
                singletonList("negative")
        );
    }

    @Test
    void shouldIncrementCountByOneAfterOneCookieBaked() {
        factory.bakeFortuneCookie();
        Assertions.assertEquals(1, factory.getCookiesBaked());
    }

    @Test
    void shouldIncrementCountByTwoAfterTwoCookiesBaked() {
        factory.bakeFortuneCookie();
        factory.bakeFortuneCookie();
        Assertions.assertEquals(2, factory.getCookiesBaked());
    }

    @Test
    void shouldSetCounterToZeroAfterResetCookieCreatedCall() {
        factory.bakeFortuneCookie();
        Assertions.assertEquals(1, factory.getCookiesBaked());
        factory.resetCookiesCreated();
        Assertions.assertEquals(0, factory.getCookiesBaked());
    }
}