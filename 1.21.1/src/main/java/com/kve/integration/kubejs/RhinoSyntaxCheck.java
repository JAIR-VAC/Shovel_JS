package com.kve.integration.kubejs;

import dev.latvian.mods.rhino.CompilerEnvirons;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.Parser;
import dev.latvian.mods.rhino.ast.ErrorCollector;
import dev.latvian.mods.rhino.ast.ParseProblem;

import java.util.ArrayList;
import java.util.List;

public final class RhinoSyntaxCheck {

    private RhinoSyntaxCheck() {}

    /** A syntax error: offset and length over the full text (lines joined with '\n'). */
    public record Problem(int offset, int length, String message) {}

    /** Parses {@code source} and returns the syntax errors (empty if valid). Rhino stops at the first error, so in practice it's 0 or 1. Never throws: an internal parser failure is treated as "no information" so the editor keeps working. */
    public static List<Problem> check(String source, String sourceName) {
        ErrorCollector collector = new ErrorCollector();
        try {
            Context cx = new dev.latvian.mods.rhino.ContextFactory().enter();
            CompilerEnvirons env = new CompilerEnvirons();
            env.initFromContext(cx);
            env.setErrorReporter(collector);
            new Parser(cx, env, collector).parse(source, sourceName, 1);
        } catch (Throwable ignored) {
        }
        List<Problem> out = new ArrayList<>();
        for (ParseProblem p : collector.getErrors()) {
            if (p.getType() != ParseProblem.Type.Error) continue;
            out.add(new Problem(p.getFileOffset(), p.getLength(), p.getMessage()));
        }
        return out;
    }
}
