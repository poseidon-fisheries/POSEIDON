/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2026, University of Oxford.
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

package uk.ac.ox.poseidon.io.sources;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.nio.charset.StandardCharsets.UTF_8;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link ZipEntryDataSource},
 * built via {@link Factories#zipEntryDataSource(Factory, String)}/
 * {@link Factories#zipEntryDataSource(Factory, String, String)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ZipEntryDataSourceFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  ZipEntryDataSource
> {

  private static final String DEFAULT_ENCODING = UTF_8.name();

  private final Factory<S, ? extends Path> path;
  private final String entry;
  private final String encoding;

  /**
   * @param path  factory for the zip archive to read
   * @param entry the name of the entry to read within the archive, using the
   *              default UTF-8 encoding
   */
  ZipEntryDataSourceFactory(
    final Factory<S, ? extends Path> path,
    final String entry
  ) {
    this.path = path;
    this.entry = entry;
    this.encoding = DEFAULT_ENCODING;
  }

  @Override
  protected ZipEntryDataSource newInstance(final S scope) {
    final Path zipPath = resolve(path, scope).get();
    try {
      final Charset charset = Charset.forName(encoding);
      final ZipFile zipFile = new ZipFile(zipPath.toFile(), charset);
      final ZipEntry zipEntry = checkNotNull(
        zipFile.getEntry(entry),
        "Zip entry %s not found in %s",
        entry,
        zipPath
      );
      return new ZipEntryDataSource(zipFile, zipEntry, charset);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
