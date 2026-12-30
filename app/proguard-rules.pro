# Keep Room generated entities/DAOs and Compose state cleanly preserved under R8.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
