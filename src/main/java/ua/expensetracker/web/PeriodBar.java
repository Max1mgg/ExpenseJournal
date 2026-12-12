package ua.expensetracker.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;
import ua.expensetracker.service.DateRange;
import ua.expensetracker.service.PeriodSelection;

/** Формує спільну панель вибору періоду для сторінок застосунку. */
final class PeriodBar {
    private static final Locale UK = Locale.forLanguageTag("uk-UA");
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private PeriodBar() { }

    /** Рендерить вкладки типів періоду та навігацію між його зсувами. */
    static String render(PeriodSelection current, LocalDate today, Function<PeriodSelection, String> href) {
        String[][] tabs = {{"day", "День"}, {"week", "Тиждень"}, {"month", "Місяць"}, {"year", "Рік"}, {"all", "Увесь час"}};
        StringBuilder html = new StringBuilder("<section class='period-bar' aria-label='Період'><nav class='segmented' aria-label='Тип періоду'>");
        for (String[] tab : tabs) {
            PeriodSelection target = PeriodSelection.parse(tab[0], "0");
            boolean active = target.key().equals(current.key());
            html.append("<a class='segment").append(active ? " is-active' aria-current='true'" : "'")
                    .append(" href='").append(PageLayout.escape(href.apply(target))).append("'>").append(tab[1]).append("</a>");
        }
        html.append("</nav>");
        if (current.all()) return html.append("<strong class='period-label'>Увесь час</strong></section>").toString();
        html.append("<div class='period-nav'><a class='icon-button' aria-label='Попередній період' href='")
                .append(PageLayout.escape(href.apply(current.previous()))).append("'>‹</a><strong class='period-label'>")
                .append(PageLayout.escape(label(current, today))).append("</strong>");
        if (current.hasNext()) html.append("<a class='icon-button' aria-label='Наступний період' href='")
                .append(PageLayout.escape(href.apply(current.next()))).append("'>›</a>");
        else html.append("<span class='icon-button is-disabled' aria-hidden='true'>›</span>");
        html.append("</div>");
        if (current.offset() != 0) html.append("<a class='button button-quiet' href='")
                .append(PageLayout.escape(href.apply(new PeriodSelection(current.period(), 0)))).append("'>До поточного</a>");
        return html.append("</section>").toString();
    }

    /** Формує локалізовану назву вибраного календарного періоду. */
    static String label(PeriodSelection p, LocalDate today) {
        if (p.all()) return "Увесь час";
        DateRange r = p.range(today);
        return switch (p.period()) {
            case DAY -> (p.offset() == 0 ? "Сьогодні · " : p.offset() == -1 ? "Учора · " : "")
                    + r.from().format(DateTimeFormatter.ofPattern("d MMMM yyyy", UK));
            case WEEK -> r.from().format(DateTimeFormatter.ofPattern("d MMM", UK)) + " – "
                    + r.to().format(DateTimeFormatter.ofPattern("d MMM yyyy", UK));
            case MONTH -> {
                String month = r.from().format(DateTimeFormatter.ofPattern("LLLL yyyy", UK));
                yield month.substring(0, 1).toUpperCase(UK) + month.substring(1);
            }
            case YEAR -> Integer.toString(r.from().getYear());
        };
    }
}