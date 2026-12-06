package ua.expensetracker.web;

/** Shared document shell for authenticated and public pages. */
final class PageLayout {
    private PageLayout() { }

    static String render(String context, String title, String active, String csrf, String toast,
                         String content, boolean authenticated, boolean chart) {
        return render(context, title, active, csrf, toast, content, authenticated, chart, false);
    }

    static String render(String context, String title, String active, String csrf, String toast,
                         String content, boolean authenticated, boolean chart, boolean toastError) {
        StringBuilder html = new StringBuilder(8192);
        html.append("<!doctype html><html lang='uk'><head><meta charset='UTF-8'>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
                .append("<meta name='color-scheme' content='light dark'><title>").append(escape(title))
                .append(" · Журнал витрат</title><link rel='stylesheet' href='").append(escape(context))
                .append("/static/app.css'></head><body>")
                .append("<a class='skip-link' href='#main'>Перейти до вмісту</a>")
                .append("<header class='site-header'><div class='header-inner'>")
                .append("<a class='brand' href='").append(escape(context)).append(authenticated ? "/dashboard'>" : "/login'>")
                .append("<span class='brand-mark' aria-hidden='true'>◈</span><span>Журнал витрат</span></a>");
        if (authenticated) {
            html.append("<nav class='primary-nav' aria-label='Головна навігація'>")
                    .append(nav(context, "/dashboard", "Витрати", active, "dashboard"))
                    .append(nav(context, "/reports", "Звіти", active, "reports"))
                    .append(nav(context, "/export", "Експорт CSV", active, "export"))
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

    static String escape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String csrfInput(String csrf) {
        return "<input type='hidden' name='_csrf' value='" + escape(csrf) + "'>";
    }

    private static String nav(String context, String href, String label, String active, String key) {
        return "<a class='nav-link" + (key.equals(active) ? " is-active' aria-current='page'" : "'")
                + " href='" + escape(context) + href + "'>" + label + "</a>";
    }
}
