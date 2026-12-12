package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.port.SourceFile
import java.nio.file.Path

/**
 * A parsing backend under test in spike S2. Every candidate gets the same input and must return facts in the IR, so
 * the harness can compare them with the mini ground truth in exactly the same way.
 */
interface Candidate {
    /** Short id used in result paths, e.g. `treesitter`. */
    val name: String

    /**
     * Extracts the facts of the three S2 rules from [files], all belonging to one repository checked out at [root].
     * Paths in [SourceFile.path] are relative to [root]; provenance must use the same relative paths.
     */
    fun extract(root: Path, files: List<SourceFile>): List<Fact>
}
