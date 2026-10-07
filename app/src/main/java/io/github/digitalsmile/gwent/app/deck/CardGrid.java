package io.github.digitalsmile.gwent.app.deck;

import io.github.digitalsmile.gwent.profile.browse.CardQuery;

import java.util.List;
import java.util.Objects;

/// The filters and the page of a grid of cards (ADR 0077, ADR 0078): the deck builder's and the
/// collection browser's. A new filter shows the first page; the page shown always lies within the
/// grid.
public final class CardGrid {

    /// Cards to a row.
    public static final int PER_ROW = 6;
    /// Cards to a page: three rows.
    public static final int PAGE = 3 * PER_ROW;

    private CardQuery query;
    /// The search as typed: the query keeps it stripped, the field must get back what it holds.
    private String search = "";
    private int page;

    public CardGrid(CardQuery query) {
        this.query = Objects.requireNonNull(query, "query");
    }

    public CardQuery query() {
        return query;
    }

    /// Filters by `value`, from the first page.
    public void query(CardQuery value) {
        query = Objects.requireNonNull(value, "value");
        page = 0;
    }

    /// The search as typed.
    public String search() {
        return search;
    }

    /// Searches names and categories for `typed`, from the first page.
    public void search(String typed) {
        search = Objects.requireNonNull(typed, "typed");
        query(query.withText(typed));
    }

    /// Pages of a grid of `cards`, at least one.
    public static int pages(int cards) {
        return Math.max(1, (cards + PAGE - 1) / PAGE);
    }

    /// The page shown, from 0.
    public int page() {
        return page;
    }

    /// Shows page `value` of a grid of `cards`, kept within it.
    public void page(int value, int cards) {
        page = Math.clamp(value, 0, pages(cards) - 1);
    }

    /// The page shown of `all`.
    public <T> List<T> slice(List<T> all) {
        page = Math.clamp(page, 0, pages(all.size()) - 1);
        int from = page * PAGE;
        return all.subList(Math.min(from, all.size()), Math.min(from + PAGE, all.size()));
    }
}
