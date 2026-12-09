# Shared Java discovery for the local compile/run scripts.
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    task_java_bin="$JAVA_HOME/bin"
elif [ -x "$PWD/.local-tools/usr/lib/jvm/java-21-openjdk-amd64/bin/javac" ]; then
    JAVA_HOME="$PWD/.local-tools/usr/lib/jvm/java-21-openjdk-amd64"
    export JAVA_HOME
    task_java_bin="$JAVA_HOME/bin"
elif command -v java >/dev/null 2>&1 && command -v javac >/dev/null 2>&1; then
    task_java_bin=""
else
    task_java_bin=""
    for task_jdk in /usr/lib/jvm/* /opt/intellij-idea-ultimate-edition/jbr "$HOME"/.jdks/*; do
        if [ -x "$task_jdk/bin/java" ] && [ -x "$task_jdk/bin/javac" ]; then
            JAVA_HOME="$task_jdk"
            export JAVA_HOME
            task_java_bin="$task_jdk/bin"
            break
        fi
    done
    if [ -z "$task_java_bin" ]; then
        printf '%s\n' 'No JDK found. Set JAVA_HOME to your JDK installation directory.' >&2
        exit 1
    fi
fi

if [ -n "$task_java_bin" ]; then
    PATH="$task_java_bin:$PATH"
    export PATH
fi

# Keep the wrapper cache inside this project, alongside its build output.
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$PWD/.gradle-user-home}"
export GRADLE_USER_HOME
