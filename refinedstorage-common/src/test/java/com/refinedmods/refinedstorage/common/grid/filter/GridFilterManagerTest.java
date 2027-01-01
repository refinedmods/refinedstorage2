package com.refinedmods.refinedstorage.common.grid.filter;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class GridFilterManagerTest {
    private static final GridFilter A = new GridFilter("A", "a", null);
    private static final GridFilter B = new GridFilter("B", "b", null);
    private static final GridFilter C = new GridFilter("C", "c", null);

    private InMemoryGridFilterRepository repository;
    private GridFilterManager sut;

    @BeforeEach
    void setUp() {
        repository = new InMemoryGridFilterRepository();
        sut = new GridFilterManager(repository);
    }

    @Test
    void shouldHaveNoFiltersInitially() {
        // Assert
        assertThat(sut.getAll()).isEmpty();
        assertThat(sut.hasActive()).isFalse();
        assertThat(sut.getActive()).isNull();
    }

    @Test
    void shouldLoadFiltersAndActiveFilterFromRepository() {
        // Arrange
        repository.saved = new GridFilters(List.of(A, B), 1);

        // Act
        final GridFilterManager manager = new GridFilterManager(repository);

        // Assert
        assertThat(manager.getAll()).containsExactly(A, B);
        assertThat(manager.getActive()).isEqualTo(B);
        assertThat(manager.isActive(1)).isTrue();
        assertThat(manager.isActive(0)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {-2, 2})
    void shouldIgnoreInvalidActiveFilterFromRepository(final int activeIndex) {
        // Arrange
        repository.saved = new GridFilters(List.of(A, B), activeIndex);

        // Act
        final GridFilterManager manager = new GridFilterManager(repository);

        // Assert
        assertThat(manager.getAll()).containsExactly(A, B);
        assertThat(manager.hasActive()).isFalse();
    }

    @Test
    void shouldAddAndActivateFilter() {
        // Act
        add(A);
        add(B);

        // Assert
        assertThat(sut.getAll()).containsExactly(A, B);
        assertThat(sut.getActive()).isEqualTo(B);
        assertThat(repository.saved).isEqualTo(new GridFilters(List.of(A, B), 1));
    }

    @Test
    void shouldActivateFilter() {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.activate(0);

        // Assert
        assertThat(sut.getActive()).isEqualTo(A);
        assertThat(repository.saved).isNotNull();
        assertThat(repository.saved.activeIndex()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 2})
    void shouldNotActivateFilterThatDoesNotExist(final int index) {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.activate(index);

        // Assert
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @Test
    void shouldActivateInactiveFilterWhenToggling() {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.toggle(0);

        // Assert
        assertThat(sut.getActive()).isEqualTo(A);
        assertThat(repository.saved).isNotNull();
        assertThat(repository.saved.activeIndex()).isZero();
    }

    @Test
    void shouldClearActiveFilterWhenToggling() {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.toggle(1);

        // Assert
        assertThat(sut.hasActive()).isFalse();
        assertThat(repository.saved).isNotNull();
        assertThat(repository.saved.activeIndex()).isEqualTo(GridFilters.NONE_ACTIVE);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 2})
    void shouldNotToggleFilterThatDoesNotExist(final int index) {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.toggle(index);

        // Assert
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @Test
    void shouldClearActiveFilter() {
        // Arrange
        add(A);

        // Act
        sut.clearActive();

        // Assert
        assertThat(sut.hasActive()).isFalse();
        assertThat(sut.isActive(0)).isFalse();
        assertThat(sut.getAll()).containsExactly(A);
        assertThat(repository.saved).isEqualTo(new GridFilters(List.of(A), GridFilters.NONE_ACTIVE));
    }

    @Test
    void shouldRemoveActiveFilterAndClearIt() {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.remove(1);

        // Assert
        assertThat(sut.getAll()).containsExactly(A);
        assertThat(sut.hasActive()).isFalse();
        assertThat(repository.saved).isEqualTo(new GridFilters(List.of(A), GridFilters.NONE_ACTIVE));
    }

    @Test
    void shouldKeepActiveFilterWhenRemovingFilterBeforeIt() {
        // Arrange
        add(A);
        add(B);
        add(C);
        sut.activate(1);

        // Act
        sut.remove(0);

        // Assert
        assertThat(sut.getAll()).containsExactly(B, C);
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @Test
    void shouldKeepActiveFilterWhenRemovingFilterAfterIt() {
        // Arrange
        add(A);
        add(B);
        add(C);
        sut.activate(1);

        // Act
        sut.remove(2);

        // Assert
        assertThat(sut.getAll()).containsExactly(A, B);
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void shouldNotRemoveFilterThatDoesNotExist(final int index) {
        // Arrange
        add(A);

        // Act
        sut.remove(index);

        // Assert
        assertThat(sut.getAll()).containsExactly(A);
        assertThat(sut.getActive()).isEqualTo(A);
    }

    @Test
    void shouldMoveActiveFilter() {
        // Arrange
        add(A);
        add(B);
        add(C);
        sut.activate(0);

        // Act
        sut.move(0, 2);

        // Assert
        assertThat(sut.getAll()).containsExactly(B, C, A);
        assertThat(sut.getActive()).isEqualTo(A);
        assertThat(repository.saved).isEqualTo(new GridFilters(List.of(B, C, A), 2));
    }

    @Test
    void shouldKeepActiveFilterWhenMovingFilterDownOverIt() {
        // Arrange
        add(A);
        add(B);
        add(C);
        sut.activate(1);

        // Act
        sut.move(0, 2);

        // Assert
        assertThat(sut.getAll()).containsExactly(B, C, A);
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @Test
    void shouldKeepActiveFilterWhenMovingFilterUpOverIt() {
        // Arrange
        add(A);
        add(B);
        add(C);
        sut.activate(1);

        // Act
        sut.move(2, 0);

        // Assert
        assertThat(sut.getAll()).containsExactly(C, A, B);
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @Test
    void shouldKeepActiveFilterWhenMovingFiltersAroundIt() {
        // Arrange
        add(A);
        add(B);
        add(C);
        sut.activate(2);

        // Act
        sut.move(0, 1);

        // Assert
        assertThat(sut.getAll()).containsExactly(B, A, C);
        assertThat(sut.getActive()).isEqualTo(C);
    }

    @Test
    void shouldTrackActiveFilterByPositionWhenFiltersAreEqual() {
        // Arrange
        add(A);
        add(A);
        sut.activate(1);

        // Act
        sut.move(1, 0);

        // Assert
        assertThat(sut.isActive(0)).isTrue();
        assertThat(sut.isActive(1)).isFalse();
    }

    @Test
    void shouldMoveFilterWithoutActiveFilter() {
        // Arrange
        add(A);
        add(B);
        sut.clearActive();

        // Act
        sut.move(1, 0);

        // Assert
        assertThat(sut.getAll()).containsExactly(B, A);
        assertThat(sut.hasActive()).isFalse();
    }

    @Test
    void shouldNotMoveFilterToSamePosition() {
        // Arrange
        add(A);
        add(B);
        repository.saved = null;

        // Act
        sut.move(1, 1);

        // Assert
        assertThat(sut.getAll()).containsExactly(A, B);
        assertThat(repository.saved).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 2})
    void shouldNotMoveFilterToOrFromPositionThatDoesNotExist(final int index) {
        // Arrange
        add(A);
        add(B);

        // Act
        sut.move(index, 0);
        sut.move(0, index);

        // Assert
        assertThat(sut.getAll()).containsExactly(A, B);
        assertThat(sut.getActive()).isEqualTo(B);
    }

    @Test
    void shouldNotAllowModifyingFilterList() {
        // Arrange
        add(A);

        final List<GridFilter> all = sut.getAll();

        // Act
        final Throwable thrown = catchThrowable(() -> all.add(B));

        // Assert
        assertThat(thrown).isInstanceOf(UnsupportedOperationException.class);
    }

    private void add(final GridFilter filter) {
        sut.addAndActivate(filter.name(), filter.query(), filter.icon());
    }

    private static class InMemoryGridFilterRepository implements GridFilterRepository {
        @Nullable
        private GridFilters saved;

        @Override
        public void save(final GridFilters filters) {
            this.saved = filters;
        }

        @Override
        public GridFilters load() {
            return saved == null ? GridFilters.EMPTY : saved;
        }
    }
}
