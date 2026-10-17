package retrofit2.http
annotation class Body
annotation class GET(val value: String)
annotation class POST(val value: String)
annotation class Multipart
annotation class Part(val value: String = "")
annotation class Path(val value: String)
annotation class Query(val value: String)
