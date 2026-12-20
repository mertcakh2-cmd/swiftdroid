plugins { kotlin("jvm") version "2.0.21" apply false }
allprojects { group = "io.github.mertcakh2cmd"; version = (findProperty("ver") as String?) ?: "0.1.0" }
