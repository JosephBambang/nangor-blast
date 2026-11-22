# Nangor Blast build targets. Every target delegates to the committed Gradle wrapper.
# Run from the repository root. On Windows, install GNU make (for example
# `winget install ezwinports.make`) and run it from PowerShell, cmd, or Git Bash.

ifeq ($(OS),Windows_NT)
    GRADLEW := gradlew.bat
    APP     := build\install\nangor-blast\bin\nangor-blast.bat
else
    GRADLEW := ./gradlew
    APP     := build/install/nangor-blast/bin/nangor-blast
endif

.PHONY: all build run run-gui test clean

all: build

## build: compile, test-compile, and package the program into build/install
build:
	$(GRADLEW) build installDist -x test

## run: start the terminal (CLI) game
run: build
	$(APP)

## run-gui: start the JavaFX window (bonus B01)
run-gui: build
	$(APP) --gui

## test: run all JUnit tests
test:
	$(GRADLEW) test

## clean: remove build output and logs
clean:
	$(GRADLEW) clean
