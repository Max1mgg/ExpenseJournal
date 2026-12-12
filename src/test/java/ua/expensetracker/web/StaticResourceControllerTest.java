package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Перевіряє кешування статичних ресурсів і їхніх ETag. */
class StaticResourceControllerTest {
    /** Переконується, що повторний запит повертає той самий кешований ресурс. */
    @Test
    void reusesCachedAssetBytesAndEtag() throws Exception {
        StaticResourceController controller = new StaticResourceController();

        Object first = controller.cachedAsset("app.css");
        Object second = controller.cachedAsset("app.css");

        assertThat(first).isSameAs(second);
    }
}
