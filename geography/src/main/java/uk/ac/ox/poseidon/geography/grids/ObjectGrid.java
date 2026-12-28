/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
 *
 * University of Oxford means the Chancellor, Masters and Scholars of the
 * University of Oxford, having an administrative office at Wellington
 * Square, Oxford OX1 2JD, UK.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package uk.ac.ox.poseidon.geography.grids;

import static uk.ac.ox.poseidon.core.MasonUtils.bagToStream;

import com.google.common.collect.Streams;
import java.util.Iterator;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nonnull;
import sim.field.grid.SparseGrid2D;
import sim.util.Bag;
import sim.util.Int2D;
import uk.ac.ox.poseidon.core.MasonUtils;

/**
 * An {@link AbstractGrid} placing arbitrary objects of type {@code T} on cells
 * (a MASON {@link SparseGrid2D}, so multiple objects can share a cell).
 */
public abstract class ObjectGrid<T>
  extends AbstractGrid<SparseGrid2D>
  implements Iterable<T>
{

  /** @param modelGrid the grid this is defined over; starts empty */
  protected ObjectGrid(final ModelGrid modelGrid) {
    super(
      modelGrid,
      new SparseGrid2D(modelGrid.getGridWidth(), modelGrid.getGridHeight())
    );
  }

  /**
   * @param modelGrid the grid this is defined over
   * @param field     the underlying MASON field to use directly (not copied)
   */
  protected ObjectGrid(final ModelGrid modelGrid, final SparseGrid2D field) {
    super(modelGrid, field);
  }

  /** @return the cell {@code object} is placed on */
  public Cell getCell(final T object) {
    final Int2D location = field.getObjectLocation(object);
    return new Cell(location.x, location.y);
  }

  /** @return the objects placed on {@code cell} */
  public Stream<T> getObjectsAt(final Cell cell) {
    return bagToStream(field.getObjectsAtLocation(cell.getX(), cell.getY()));
  }

  /** @return whether any object is placed on {@code cell} */
  public boolean anyObjectsAt(final Cell cell) {
    return numObjectsAt(cell) > 0;
  }

  /** @return the number of objects placed on {@code cell} */
  public int numObjectsAt(final Cell cell) {
    return field.numObjectsAtLocation(cell.getX(), cell.getY());
  }

  @Override
  @Nonnull
  public Iterator<T> iterator() {
    return MasonUtils.<T>bagToStream(field.allObjects).iterator();
  }

  /** @return every object on this grid */
  public Stream<T> stream() {
    return Streams.stream(iterator());
  }

  /** @return {@code object}'s unique id, used by {@link #getObject} */
  protected abstract String getObjectId(T object);

  /** @return the object with the given id, if one exists on this grid */
  @SuppressWarnings({ "unchecked", "checkstyle:ReturnCount" })
  public Optional<T> getObject(final String id) {
    // A grid holds few objects, so scan the field without allocating a stream.
    final Bag objects = field.allObjects;
    for (int i = 0; i < objects.numObjs; i++) {
      final T object = (T) objects.objs[i];
      if (getObjectId(object).equals(id)) return Optional.of(object);
    }
    return Optional.empty();
  }

  /**
   * @return an independent copy of the underlying field: changing either field
   *         leaves the other as it was (the placed objects themselves are
   *         shared)
   */
  public SparseGrid2D copyOfField() {
    final SparseGrid2D copy = new SparseGrid2D(
      field.getWidth(),
      field.getHeight()
    );
    forEach(object ->
      copy.setObjectLocation(object, field.getObjectLocation(object))
    );
    return copy;
  }
}
