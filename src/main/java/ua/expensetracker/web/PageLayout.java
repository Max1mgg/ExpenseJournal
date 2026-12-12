package ua.expensetracker.web;

/** Формує спільну HTML-оболонку для автентифікованих і публічних сторінок. */
final class PageLayout {
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private PageLayout() { }

    /** Рендерить сторінку без спеціальної обробки повідомлення про помилку. */
    static String render(String context, String title, String active, String csrf, String toast,
                         String content, boolean authenticated, boolean chart) {
        return render(context, title, active, csrf, toast, content, authenticated, chart, false);
    }

    /** Рендерить сторінку з ознакою повідомлення про помилку. */
    static String render(String context, String title, String active, String csrf, String toast,
                         String content, boolean authenticated, boolean chart, boolean toastError) {
        return render(context, title, active, csrf, toast, content, authenticated, chart, toastError, null, 0);
    }

    /** Формує повний HTML-документ зі спільною навігацією та підключенням ресурсів. */
    static String render(String context, String title, String active, String csrf, String toast,
                         String content, boolean authenticated, boolean chart, boolean toastError,
                         String period, int offset) {
        StringBuilder html = new StringBuilder(8192);
        html.append("<!doctype html><html lang='uk'><head><meta charset='UTF-8'>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
                .append("<meta name='color-scheme' content='light dark'><title>").append(escape(title))
                .append(" · Журнал витрат</title><link rel='stylesheet' href='").append(escape(context))
                .append("/static/app.css'></head><body>")
                .append("<a class='skip-link' href='#main'>Перейти до вмісту</a>")
                .append("<header class='site-header'><div class='header-inner'>")
                .append("<a class='brand' href='").append(escape(context)).append(authenticated
                        ? escape(periodHref("/dashboard", period, offset)) + "'>" : "/login'>")
                .append("<span class='brand-mark' aria-hidden='true'>◈</span><span>Журнал витрат</span></a>");
        if (authenticated) {
            String dashboardHref = periodHref("/dashboard", period, offset);
            String reportsHref = periodHref("/reports", period, offset);
            html.append("<nav class='primary-nav' aria-label='Головна навігація'>")
                    .append(nav(context, dashboardHref, "Витрати", active, "dashboard"))
                    .append(nav(context, reportsHref, "Звіти", active, "reports"))
                    .append("<form method='post' action='").append(escape(context)).append("/logout' class='nav-logout'>")
                    .append(csrfInput(csrf)).append("<button class='button button-quiet' type='submit'>Вийти</button></form></nav>");
        }
        html.append("</div></header><main id='main' class='page-shell'>");
        if (toast != null && !toast.isBlank()) html.append(toastError
                ? "<div class='toast toast-error' role='alert'><span>"
                : "<div class='toast' role='status' aria-live='polite'><span>")
                .append(escape(toast)).append("</span><button type='button' class='icon-button toast-close' aria-label='Закрити повідомлення'>×</button></div>");
        html.append(content).append("</main><footer class='site-footer'><div class='footer-inner'>Журнал витрат <span>·</span> Особистий облік без зайвого</div></footer>");
        if (chart) html.append("<script defer src='").append(escape(context)).append("/static/chart.js'></script>");
        html.append("<script defer src='").append(escape(context)).append("/static/app.js'></script></body></html>");
        return html.toString();
    }

    /** Екранує HTML-спеціальні символи та обробляє відсутній текст. */
    static String escape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Формує приховане поле з CSRF-токеном для POST-форми. */
    static String csrfInput(String csrf) {
        return "<input type='hidden' name='_csrf' value='" + escape(csrf) + "'>";
    }

    /** Формує посилання навігації та позначає активну сторінку. */
    private static String nav(String context, String href, String label, String active, String key) {
        return "<a class='nav-link" + (key.equals(active) ? " is-active' aria-current='page'" : "'")
                + " href='" + escape(context) + escape(href) + "'>" + label + "</a>";
    }

    /** Додає період і його зсув до шляху сторінки, якщо вони задані. */
    private static String periodHref(String path, String period, int offset) {
        if (period == null) return path;
        return path + "?period=" + java.net.URLEncoder.encode(period, java.nio.charset.StandardCharsets.UTF_8)
                + (offset == 0 ? "" : "&offset=" + offset);
    }
}
