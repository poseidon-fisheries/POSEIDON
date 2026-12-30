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

package uk.ac.ox.poseidon.geography.vectors;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableList;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import lombok.*;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.geotools.api.data.DataStore;
import org.geotools.api.data.DataStoreFinder;
import org.geotools.data.simple.SimpleFeatureCollection;
import org.geotools.data.simple.SimpleFeatureIterator;
import org.locationtech.jts.geom.Geometry;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} that reads every feature's geometry out of an
 * ESRI shapefile (via GeoTools) into an immutable list. There's no separate
 * plain component class here: the produced {@link Collection} is returned
 * as-is, with no wrapper type to carry documentation, so this factory carries
 * the behavior doc directly. Built via
 * {@link Factories#geometriesFromShapeFile(Factory)} in this package.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class GeometriesFromShapeFileFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  Collection<Geometry>
> {

  @NonNull
  private final Factory<? super S, ? extends Path> path;

  @Override
  protected List<Geometry> newInstance(final S scope) {
    final Path filePath = resolve(this.path, scope).get();
    return readShapeFile(filePath);
  }

  private List<Geometry> readShapeFile(final Path path) {
    try {
      final Map<String, URL> params = Map.of(
        "url",
        path.toFile().toURI().toURL()
      );
      final DataStore dataStore = DataStoreFinder.getDataStore(params);
      final SimpleFeatureCollection featureCollection = dataStore
        .getFeatureSource(dataStore.getTypeNames()[0])
        .getFeatures();
      final ImmutableList.Builder<Geometry> geometries =
        ImmutableList.builder();
      try (
        final SimpleFeatureIterator iterator = featureCollection.features()
      ) {
        while (iterator.hasNext())
          if (
            iterator.next().getDefaultGeometry() instanceof
              final Geometry geometry
          ) geometries.add(geometry);
      }
      dataStore.dispose();
      return geometries.build();
    } catch (final IOException e) {
      throw new RuntimeException(e);
    }
  }
}
