package com.alza36;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keeps the code style rules (see CLAUDE.md):
 * <ul>
 *   <li>comments are English,</li>
 *   <li>log lines come from {@code LogMessage} and exception texts from {@code ErrorMessage}/{@code LogMessage},
 *       never from a string literal at the call,</li>
 *   <li>a Turkish text (content shown to users or sent to the LLM) lives only in a constant or a message enum.</li>
 * </ul>
 */
class CodeStyleTests {

    private static final Path MAIN = Path.of("src/main/java");
    private static final Path TEST = Path.of("src/test/java");
    private static final Pattern TURKISH_LETTERS = Pattern.compile("[çğıöşüÇĞİÖŞÜ]");
    private static final Pattern LOG_WITH_LITERAL = Pattern.compile("\\blog\\.(trace|debug|info|warn|error)\\(\\s*\"");
    private static final Pattern EXCEPTION_WITH_LITERAL = Pattern.compile("\\bnew\\s+\\w*Exception\\(\\s*\"");
    private static final Pattern ENUM_CONSTANT = Pattern.compile("^[A-Z][A-Z0-9_]*\\(");
    private static final String CONSTANT_MODIFIERS = "static final";
    private static final String ENUM_DECLARATION = "enum ";

    /** A source file split into its comments, its string literals and its code (literals reduced to ""). */
    private record Lexed(Path path, List<String> comments, List<Literal> literals, String code) {}

    /** A string literal and the code of the statement it belongs to. */
    private record Literal(String text, String statement) {}

    @Test
    void commentsAreEnglish() {
        List<String> turkish = Stream.concat(sources(MAIN), sources(TEST))
                .flatMap(file -> file.comments().stream()
                        .filter(comment -> TURKISH_LETTERS.matcher(comment).find())
                        .map(comment -> file.path() + ": " + comment.strip()))
                .toList();
        assertThat(turkish).isEmpty();
    }

    @Test
    void logLinesAndExceptionsUseMessageEnums() {
        List<String> literals = sources(MAIN)
                .filter(file -> LOG_WITH_LITERAL.matcher(file.code()).find()
                        || EXCEPTION_WITH_LITERAL.matcher(file.code()).find())
                .map(file -> file.path().toString())
                .toList();
        assertThat(literals).isEmpty();
    }

    @Test
    void turkishTextLivesOnlyInConstants() {
        List<String> inline = sources(MAIN)
                .flatMap(file -> file.literals().stream()
                        .filter(literal -> TURKISH_LETTERS.matcher(literal.text()).find())
                        .filter(literal -> !isConstant(file, literal.statement()))
                        .map(literal -> file.path() + ": " + literal.text()))
                .toList();
        assertThat(inline).isEmpty();
    }

    private static boolean isConstant(Lexed file, String statement) {
        return statement.contains(CONSTANT_MODIFIERS)
                || file.code().contains(ENUM_DECLARATION) && ENUM_CONSTANT.matcher(statement.strip()).find();
    }

    private static Stream<Lexed> sources(Path root) {
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(p -> p.toString().endsWith(".java")).map(CodeStyleTests::lex).toList().stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A small Java lexer: enough to tell comments, string literals, text blocks and char literals apart. */
    private static Lexed lex(Path path) {
        String src;
        try {
            src = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        List<String> comments = new ArrayList<>();
        List<Literal> literals = new ArrayList<>();
        StringBuilder code = new StringBuilder();
        int statementStart = 0;
        int i = 0;
        while (i < src.length()) {
            char c = src.charAt(i);
            if (src.startsWith("//", i)) {
                int end = src.indexOf('\n', i);
                end = end < 0 ? src.length() : end;
                comments.add(src.substring(i, end));
                i = end;
            } else if (src.startsWith("/*", i)) {
                int end = src.indexOf("*/", i + 2) + 2;
                comments.add(src.substring(i, end));
                i = end;
            } else if (src.startsWith("\"\"\"", i)) {
                int end = src.indexOf("\"\"\"", i + 3) + 3;
                literals.add(new Literal(src.substring(i, end), code.substring(statementStart)));
                code.append("\"\"");
                i = end;
            } else if (c == '"' || c == '\'') {
                int end = i + 1;
                while (src.charAt(end) != c) {
                    end += src.charAt(end) == '\\' ? 2 : 1;
                }
                if (c == '"') {
                    literals.add(new Literal(src.substring(i, end + 1), code.substring(statementStart)));
                }
                code.append(c).append(c);
                i = end + 1;
            } else {
                code.append(c);
                if (c == ';' || c == '{' || c == '}') {
                    statementStart = code.length();
                }
                i++;
            }
        }
        return new Lexed(path, comments, literals, code.toString());
    }
}
