package sdc.taskmanagement.common.response.metadata;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequestPaginationTest {

    @Test
    void constructor_shouldSetFields() {
        RequestPagination pagination = new RequestPagination(1, 10);

        assertThat(pagination.page()).isEqualTo(1);
        assertThat(pagination.pageSize()).isEqualTo(10);
    }

    @Test
    void constructor_withNullValues() {
        RequestPagination pagination = new RequestPagination(null, null);

        assertThat(pagination.page()).isNull();
        assertThat(pagination.pageSize()).isNull();
    }

    @Test
    void equalsAndHashCode() {
        RequestPagination p1 = new RequestPagination(1, 10);
        RequestPagination p2 = new RequestPagination(1, 10);

        assertThat(p1).isEqualTo(p2);
        assertThat(p1.hashCode()).hasSameHashCodeAs(p2.hashCode());
    }

    @Test
    void toString_shouldContainFields() {
        RequestPagination pagination = new RequestPagination(2, 20);

        assertThat(pagination.toString()).contains("2");
        assertThat(pagination.toString()).contains("20");
    }
}

class ResponsePaginationTest {

    @Test
    void constructor_shouldSetFields() {
        ResponsePagination pagination = new ResponsePagination(1, 10, 100, 10, true);

        assertThat(pagination.page()).isEqualTo(1);
        assertThat(pagination.pageSize()).isEqualTo(10);
        assertThat(pagination.total()).isEqualTo(100);
        assertThat(pagination.totalPages()).isEqualTo(10);
        assertThat(pagination.hasNext()).isTrue();
    }

    @Test
    void constructor_withNoNextPage() {
        ResponsePagination pagination = new ResponsePagination(1, 10, 5, 1, false);

        assertThat(pagination.page()).isEqualTo(1);
        assertThat(pagination.total()).isEqualTo(5);
        assertThat(pagination.hasNext()).isFalse();
    }

    @Test
    void equalsAndHashCode() {
        ResponsePagination p1 = new ResponsePagination(1, 10, 100, 10, true);
        ResponsePagination p2 = new ResponsePagination(1, 10, 100, 10, true);

        assertThat(p1).isEqualTo(p2);
        assertThat(p1.hashCode()).hasSameHashCodeAs(p2.hashCode());
    }

    @Test
    void toString_shouldContainFields() {
        ResponsePagination pagination = new ResponsePagination(2, 20, 50, 3, true);

        assertThat(pagination.toString()).contains("2");
        assertThat(pagination.toString()).contains("50");
    }
}

class SortTest {

    @Test
    void constructor_shouldSetFields() {
        Sort sort = new Sort("createdAt", "desc");

        assertThat(sort.sortBy()).isEqualTo("createdAt");
        assertThat(sort.sortOrder()).isEqualTo("desc");
    }

    @Test
    void constructor_withNullValues() {
        Sort sort = new Sort(null, null);

        assertThat(sort.sortBy()).isNull();
        assertThat(sort.sortOrder()).isNull();
    }

    @Test
    void equalsAndHashCode() {
        Sort s1 = new Sort("title", "asc");
        Sort s2 = new Sort("title", "asc");

        assertThat(s1).isEqualTo(s2);
        assertThat(s1.hashCode()).hasSameHashCodeAs(s2.hashCode());
    }

    @Test
    void toString_shouldContainFields() {
        Sort sort = new Sort("username", "desc");

        assertThat(sort.toString()).contains("username");
        assertThat(sort.toString()).contains("desc");
    }
}
