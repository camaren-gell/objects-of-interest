package chess.ai;

import chess.board.Board;
import chess.board.Position;
import chess.pieces.Color;
import chess.pieces.King;
import chess.pieces.Piece;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A computer player with three difficulty levels. */
public class AIPlayer {
    /** How well the computer plays. */
    public enum Difficulty { EASY, MEDIUM, HARD }

    /** A move from one square to another. */
    public record Move(Position from, Position to) {
    }

    private final Random random = new Random();

    /** Returns the chosen move for the side, or null if it has no legal moves. */
    public Move chooseMove(Board board, Color side, Difficulty difficulty) {
        List<Move> moves = legalMoves(board, side);
        if (moves.isEmpty()) {
            return null;
        }
        if (difficulty == Difficulty.EASY) {
            return moves.get(random.nextInt(moves.size()));
        }

        Color enemy = opponent(side);
        int bestScore = Integer.MIN_VALUE;
        List<Move> best = new ArrayList<>();
        for (Move m : moves) {
            Piece moved = board.getPiece(m.from());
            Piece captured = apply(board, m);

            int score = value(captured) * 10;
            if (difficulty == Difficulty.HARD) {
                List<Move> replies = legalMoves(board, enemy);
                if (replies.isEmpty() && inCheck(board, enemy)) {
                    score += 10000; // checkmate
                } else {
                    // Subtract the most valuable piece the opponent could take in reply
                    int worstLoss = 0;
                    for (Move r : replies) {
                        worstLoss = Math.max(worstLoss, value(board.getPiece(r.to())));
                    }
                    score -= worstLoss * 10;
                }
            }
            undo(board, m, moved, captured);

            if (score > bestScore) {
                bestScore = score;
                best.clear();
            }
            if (score == bestScore) {
                best.add(m);
            }
        }
        // Pick randomly among equally good moves so games vary
        return best.get(random.nextInt(best.size()));
    }

    /** Every move for the side that does not leave its own king in check. */
    private List<Move> legalMoves(Board board, Color side) {
        List<Move> moves = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(new Position(row, col));
                if (piece == null || piece.getColor() != side) {
                    continue;
                }
                for (Position to : piece.possibleMoves(board)) {
                    Move m = new Move(piece.getPosition(), to);
                    Piece captured = apply(board, m);
                    boolean safe = !inCheck(board, side);
                    undo(board, m, piece, captured);
                    if (safe) {
                        moves.add(m);
                    }
                }
            }
        }
        return moves;
    }

    /** True if the side's king is attacked by any enemy piece. */
    private boolean inCheck(Board board, Color side) {
        Position kingSquare = null;
        for (int row = 0; row < 8 && kingSquare == null; row++) {
            for (int col = 0; col < 8; col++) {
                Piece p = board.getPiece(new Position(row, col));
                if (p instanceof King && p.getColor() == side) {
                    kingSquare = p.getPosition();
                    break;
                }
            }
        }
        if (kingSquare == null) {
            return false;
        }
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece p = board.getPiece(new Position(row, col));
                if (p != null && p.getColor() != side && p.possibleMoves(board).contains(kingSquare)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Plays the move on the board and returns whatever piece was captured. */
    private Piece apply(Board board, Move m) {
        Piece moving = board.getPiece(m.from());
        Piece captured = board.getPiece(m.to());
        board.setPiece(m.to(), moving);
        board.setPiece(m.from(), null);
        moving.move(m.to());
        return captured;
    }

    /** Reverses apply, restoring the moved and captured pieces. */
    private void undo(Board board, Move m, Piece moved, Piece captured) {
        moved.move(m.from());
        board.setPiece(m.from(), moved);
        board.setPiece(m.to(), captured);
    }

    private Color opponent(Color side) {
        return side == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    /** Material value of a piece (0 for an empty square). */
    private int value(Piece piece) {
        if (piece == null) {
            return 0;
        }
        switch (piece.getSymbol().charAt(1)) {
            case 'p': return 1;
            case 'N': return 3;
            case 'B': return 3;
            case 'R': return 5;
            case 'Q': return 9;
            default: return 100; // king
        }
    }
}