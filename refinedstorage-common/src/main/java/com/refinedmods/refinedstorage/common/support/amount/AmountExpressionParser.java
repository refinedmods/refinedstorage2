package com.refinedmods.refinedstorage.common.support.amount;

import com.refinedmods.refinedstorage.query.lexer.Lexer;
import com.refinedmods.refinedstorage.query.lexer.LexerException;
import com.refinedmods.refinedstorage.query.lexer.LexerTokenMapping;
import com.refinedmods.refinedstorage.query.lexer.LexerTokenMappings;
import com.refinedmods.refinedstorage.query.lexer.Source;
import com.refinedmods.refinedstorage.query.lexer.Token;
import com.refinedmods.refinedstorage.query.lexer.TokenType;
import com.refinedmods.refinedstorage.query.parser.Associativity;
import com.refinedmods.refinedstorage.query.parser.Operator;
import com.refinedmods.refinedstorage.query.parser.Parser;
import com.refinedmods.refinedstorage.query.parser.ParserException;
import com.refinedmods.refinedstorage.query.parser.ParserOperatorMappings;
import com.refinedmods.refinedstorage.query.parser.node.BinOpNode;
import com.refinedmods.refinedstorage.query.parser.node.LiteralNode;
import com.refinedmods.refinedstorage.query.parser.node.Node;
import com.refinedmods.refinedstorage.query.parser.node.ParenNode;
import com.refinedmods.refinedstorage.query.parser.node.UnaryOpNode;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AmountExpressionParser {
    private static final LexerTokenMappings TOKEN_MAPPINGS = new LexerTokenMappings()
        .addMapping(new LexerTokenMapping("+", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("-", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("*", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("/", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("(", TokenType.PAREN_OPEN))
        .addMapping(new LexerTokenMapping(")", TokenType.PAREN_CLOSE));
    private static final ParserOperatorMappings OPERATOR_MAPPINGS = new ParserOperatorMappings()
        .addBinaryOperatorUsableAsUnary("+", new Operator(0, Associativity.LEFT))
        .addBinaryOperatorUsableAsUnary("-", new Operator(0, Associativity.LEFT))
        .addBinaryOperator("*", new Operator(1, Associativity.LEFT))
        .addBinaryOperator("/", new Operator(1, Associativity.LEFT));
    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL128;
    private static final Pattern NUMBER_WITH_UNIT = Pattern.compile("(\\d+(?:\\.\\d+)?)([kmgt])");
    private static final Map<String, BigDecimal> UNIT_MULTIPLIERS = Map.of(
        "k", new BigDecimal("1000"),
        "m", new BigDecimal("1000000"),
        "g", new BigDecimal("1000000000"),
        "t", new BigDecimal("1000000000000")
    );

    private AmountExpressionParser() {
    }

    static Optional<BigDecimal> parse(final String expression) {
        try {
            final List<Node> nodes = getNodes(getTokens(expression));
            if (nodes.size() != 1) {
                return Optional.empty();
            }
            return Optional.of(evaluate(nodes.getFirst()));
        } catch (final LexerException | ParserException | InvalidExpressionException | ArithmeticException e) {
            return Optional.empty();
        }
    }

    private static List<Token> getTokens(final String expression) {
        final Lexer lexer = new Lexer(new Source("Amount input", expression), TOKEN_MAPPINGS);
        lexer.scan();
        return lexer.getTokens();
    }

    private static List<Node> getNodes(final List<Token> tokens) {
        final Parser parser = new Parser(tokens, OPERATOR_MAPPINGS);
        parser.parse();
        return parser.getNodes();
    }

    private static BigDecimal evaluate(final Node node) {
        return switch (node) {
            case LiteralNode(Token token) -> evaluateLiteral(token);
            case UnaryOpNode unaryOpNode -> evaluateUnaryOp(unaryOpNode);
            case BinOpNode binOpNode -> evaluateBinOp(binOpNode);
            case ParenNode(List<Node> nodes) when nodes.size() == 1 -> evaluate(nodes.getFirst());
            default -> throw new InvalidExpressionException();
        };
    }

    private static BigDecimal evaluateLiteral(final Token token) {
        return switch (token.type()) {
            case INTEGER_NUMBER, FLOATING_NUMBER -> new BigDecimal(token.content());
            case IDENTIFIER -> evaluateNumberWithUnit(token.content());
            default -> throw new InvalidExpressionException();
        };
    }

    private static BigDecimal evaluateNumberWithUnit(final String content) {
        final Matcher matcher = NUMBER_WITH_UNIT.matcher(content.toLowerCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new InvalidExpressionException();
        }
        final BigDecimal number = new BigDecimal(matcher.group(1));
        final BigDecimal multiplier = UNIT_MULTIPLIERS.get(matcher.group(2));
        return number.multiply(multiplier);
    }

    private static BigDecimal evaluateUnaryOp(final UnaryOpNode node) {
        final BigDecimal value = evaluate(node.node());
        return switch (node.operator().content()) {
            case "+" -> value;
            case "-" -> value.negate();
            default -> throw new InvalidExpressionException();
        };
    }

    private static BigDecimal evaluateBinOp(final BinOpNode node) {
        final BigDecimal left = evaluate(node.left());
        final BigDecimal right = evaluate(node.right());
        return switch (node.binOp().content()) {
            case "+" -> left.add(right, MATH_CONTEXT);
            case "-" -> left.subtract(right, MATH_CONTEXT);
            case "*" -> left.multiply(right, MATH_CONTEXT);
            case "/" -> left.divide(right, MATH_CONTEXT);
            default -> throw new InvalidExpressionException();
        };
    }

    private static final class InvalidExpressionException extends RuntimeException {
        private InvalidExpressionException() {
            super(null, null, false, false);
        }
    }
}
