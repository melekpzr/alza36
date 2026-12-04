/**
 * "Explain": explains an answered question in the simplest words, goes deeper on request and answers the user's
 * follow-up questions.
 *
 * <p>Cost control: explanations are cached for everyone by (question, depth, the user's answer); follow-up
 * questions are personal and have a daily quota.
 */
package com.alza36.service.tutoring;
