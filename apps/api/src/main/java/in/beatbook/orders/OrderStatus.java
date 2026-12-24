package in.beatbook.orders;

enum OrderStatus {
    NEW,
    CONFIRMED,
    PACKED;

    boolean canMoveTo(OrderStatus next) {
        return next.ordinal() == ordinal() + 1;
    }
}
