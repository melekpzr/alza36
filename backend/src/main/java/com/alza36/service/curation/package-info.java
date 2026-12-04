/**
 * A user requesting their own field.
 *
 * <p>Flow: the user types a field name → the AI assesses it (new / already exists / rejected) and, if new,
 * proposes 6-10 topics → the proposal is stored on the server → the user removes unwanted topics and accepts →
 * the field is created for that user, the user subscribes to its topics and question generation starts at once.
 *
 * <p>What gets accepted is the stored AI proposal, not text sent by the client, so no unchecked topic name can
 * reach the catalog.
 */
package com.alza36.service.curation;
