package io.github.digitalsmile.gwent.app.deck;

import io.github.digitalsmile.gwent.profile.browse.CardQuery;

import java.util.List;
import java.util.Objects;

/// The filters and the page of a grid of cards (ADR 0077, ADR 0078): the deck builder's and the
/// collection browser's. A new filter shows the first page; the page shown always lies within the
/// grid. Since ADR 0191 the grid has as many columns and rows as the window has room for
/// ([#layout]): [#PER_ROW] × [#ROWS] until it is told.
public final class CardGrid {

    /// Cards to a row, and rows to a page, until the grid is laid out.
    public static final int PER_ROW = 6;
    public static final int ROWS = 3;
    /// Cards to a page until the grid is laid out: three rows.
    public static final int PAGE = ROWS * PER_ROW;
    /// The most columns and rows a page takes, however large the window.
    public static final int MAX_COLUMNS = 12;
    public static final int MAX_ROWS = 6;

    private CardQuery query;
    private int columns = PER_ROW;
    private int rows = ROWS;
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

    /// Cards to a row.
    public int columns() {
        return columns;
    }

    /// Cards to a page.
    public int size() {
        return columns * rows;
    }

    /// Lays the page out in `columns` × `rows`, each kept between one and the most a page takes; the page
    /// shown is the one that holds the first card shown before.
    public void layout(int columns, int rows) {
        int first = page * size();
        this.columns = Math.clamp(columns, 1, MAX_COLUMNS);
        this.rows = Math.clamp(rows, 1, MAX_ROWS);
        page = first / size();
    }

    /// Pages of a grid of `cards`, at least one.
    public int pages(int cards) {
        return Math.max(1, (cards + size() - 1) / size());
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
        int from = page * size();
        return all.subList(Math.min(from, all.size()), Math.min(from + size(), all.size()));
    }
}
