.SHELLFLAGS := -eu -o pipefail -c
SHELL := /bin/bash
.PHONY: run test benchmark jmh profile server dashboard demo clean
run:
	source scripts/env.sh; ./mvnw -q -Dmaven.test.skip=true compile exec:java -Dexec.mainClass=com.marketmaker.application.EvaluationCli -Dexec.args="sample results/sample.json"
test:
	source scripts/env.sh; ./mvnw -q test
	python3 scripts/check_submission.py
benchmark:
	source scripts/env.sh; ./mvnw -q -DskipTests compile exec:java -Dexec.mainClass=com.marketmaker.application.EvaluationCli -Dexec.args="benchmark results/benchmark.json"
charts:
	python3 -m venv .tools/plots
	.tools/plots/bin/pip install -r benchmarks/requirements.txt
	.tools/plots/bin/python scripts/chart_results.py
jmh:
	source scripts/env.sh; ./mvnw -q -Pjmh -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/jmh-classpath.txt
	source scripts/env.sh; java -Xmx512m -cp "target/classes:$$(cat target/jmh-classpath.txt)" org.openjdk.jmh.Main -wi 3 -i 5 -w 1s -r 1s -f 2 -rf json -rff results/jmh.json
profile:
	source scripts/env.sh; ./mvnw -q -DskipTests compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	source scripts/env.sh; java -Xmx512m -XX:StartFlightRecording=filename=results/engine.jfr,settings=profile,dumponexit=true -cp "target/classes:$$(cat target/classpath.txt)" com.marketmaker.application.EvaluationCli benchmark results/profile-benchmark.json
server:
	source scripts/env.sh; ./mvnw -q -DskipTests package
	source scripts/env.sh; java -Xmx512m -jar target/amme-1.0.0-server.jar
dashboard:
	cd dashboard && npm ci && npm run dev -- --hostname 127.0.0.1
demo:
	docker compose up --build
verify-release:
	source scripts/env.sh; python3 scripts/final_verify.py
clean:
	source scripts/env.sh; ./mvnw -q clean
