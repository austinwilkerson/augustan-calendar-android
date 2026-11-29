# Daily reflection sources

The collection assigns 3,653 distinct excerpts to local civil dates from December 26, 2025 through December 26, 2035, inclusive (Augustan years 2026–2035). It includes all ordinary days, Christmas and Leap Day. Assignments never wrap. Outside that range, clients display no quote rather than repeat an earlier one.

## Editions

- **King James Version (1769)**: Bible text obtained from [scrollmapper/bible_databases](https://github.com/scrollmapper/bible_databases/blob/master/formats/json/KJV.json). Attribution uses the biblical book and chapter/verse, avoiding claims that every line is spoken by Jesus or Paul. The KJV is public domain in the United States; its publication remains subject to special Crown rights in the United Kingdom.
- **Marcus Aurelius, Meditations**, Meric Casaubon translation (1634), Project Gutenberg ebook 2680, via the [GITenberg mirror](https://github.com/GITenberg/Meditations_2680). Excerpts use the main text, excluding introduction, appendix, glossary and editorial notes.
- **Ralph Waldo Emerson, Essays**, 1907 Merrill edition edited by Edna H. L. Turpin, Project Gutenberg ebook 16643, via the [GITenberg mirror](https://github.com/GITenberg/Essays-by-Ralph-Waldo-Emerson_16643). Excerpts use the essays, excluding introduction and notes.

The complete source snapshots are in `sources/`. Gutenberg notices and licenses are retained with those snapshots. Original authors' texts are public domain in the United States; the application's MIT license does not override third-party rights or source notices.

## Extraction and assignment

`tools/build_quotes.py` selects complete short verses or sentences, normalizes whitespace, excludes certain narrative openings and unsuitable wording, deduplicates punctuation/case variations, and assigns themed days before ordinary days. These are source-attributed excerpts selected with automated editorial rules, not a claim that every quotation has received individual human editorial review. Theme matching uses explicit vocabulary rules; contributors are welcome to improve contextual selection.

Each record retains an ID, text, attribution, edition, source ID and locator. `tools/verify_quotes.py` checks each record against the extraction from the vendored source, every date, theme vocabulary, normalized-text uniqueness, and Android/canonical equality. It does not establish that a sentence is an author's original aphorism rather than an allusion.

`shared/quotes.json` is canonical. Android bundles an identical asset. `shared/Quotes.js` is generated for Omarchy. Dates are permanent: the builder preserves existing assignments. To correct a record, make an explicit reviewed change and check global uniqueness. To extend coverage, increase the ending year and add more source material if needed; never use modulo selection or reshuffle previous dates.
