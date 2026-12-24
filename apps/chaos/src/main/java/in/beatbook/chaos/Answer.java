package in.beatbook.chaos;

record Answer(String status, String message) {

    boolean isApplied() {
        return status.equals("APPLIED");
    }

    boolean isOutOfStock() {
        return status.equals("REFUSED") && message != null
                && (message.endsWith("out of stock") || message.matches("Only \\d+ of .* left"));
    }
}
