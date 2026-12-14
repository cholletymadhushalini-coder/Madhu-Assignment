#!/usr/bin/env bash
# Reproduces every result in the report (base seed 2026).
cd "$(dirname "$0")/.."
P=0.1625
for b in 1 2 3 4 5 6 7; do java -jar measles-sim.jar check --board $b --runs 500 --p $P --quiet; done > results/check_all_boards.txt
java -jar measles-sim.jar compare --runs 200 --p $P --set A --quiet --out results/setA > results/compare_setA.txt
java -jar measles-sim.jar compare --runs 200 --p $P --set B --quiet --out results/setB > results/compare_setB.txt
java -jar measles-sim.jar compare --runs 200 --p $P --set A --isolation on --quiet --out results/isolation > results/compare_isolation.txt
java -jar measles-sim.jar compare --runs 200 --p $P --set A --catch-up on --coverage 0.5 --quiet --out results/catchup50 > results/compare_catchup50.txt
java -jar measles-sim.jar compare --runs 200 --p 0.15 --set A --quiet --out results/p015 > results/compare_p015.txt
echo ALLDONE > results/done.txt
