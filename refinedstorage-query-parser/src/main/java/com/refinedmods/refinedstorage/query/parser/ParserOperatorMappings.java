package com.refinedmods.refinedstorage.query.parser;

import com.refinedmods.refinedstorage.query.lexer.Token;
import com.refinedmods.refinedstorage.query.lexer.TokenType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ParserOperatorMappings {
    public static final ParserOperatorMappings DEFAULT_MAPPINGS = new ParserOperatorMappings()
        .addBinaryOperator("||", new Operator(0, Associativity.LEFT))
        .addBinaryOperator("&&", new Operator(1, Associativity.LEFT));

    private final Map<String, Operator> binaryOperatorPrecedenceMap = new HashMap<>();
    private final Set<String> binaryOperatorsUsableAsUnary = new HashSet<>();

    public ParserOperatorMappings addBinaryOperator(final String content, final Operator operator) {
        binaryOperatorPrecedenceMap.put(content, operator);
        return this;
    }

    public ParserOperatorMappings addBinaryOperatorUsableAsUnary(final String content, final Operator operator) {
        addBinaryOperator(content, operator);
        binaryOperatorsUsableAsUnary.add(content);
        return this;
    }

    public boolean isUnaryOperator(final Token token) {
        return token.type() == TokenType.UNARY_OP
            || (token.type() == TokenType.BIN_OP && binaryOperatorsUsableAsUnary.contains(token.content()));
    }

    public Operator getOperator(final Token token) {
        return binaryOperatorPrecedenceMap.get(token.content());
    }
}
