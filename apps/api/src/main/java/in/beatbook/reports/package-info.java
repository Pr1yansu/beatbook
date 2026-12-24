/**
 * Read-only totals for managers. These add up rows from several modules, so they ask the database directly and use
 * no other module's classes. Row-level security still limits every query to one organisation.
 */
package in.beatbook.reports;
