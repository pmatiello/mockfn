(ns me.pmatiello.mockfn.plain-test
  (:require [clojure.test :refer :all]
            [me.pmatiello.mockfn.fixtures :as f]
            [me.pmatiello.mockfn.internal.mock :as mock]
            [me.pmatiello.mockfn.matchers :as matchers]
            [me.pmatiello.mockfn.plain :as plain])
  (:import (clojure.lang Compiler$CompilerException ExceptionInfo Keyword)))

(deftest providing-test
  (testing "mocks functions without arguments"
    (plain/providing
      [(f/one-fn) :mocked]
      (is (= :mocked (f/one-fn)))))

  (testing "mocks functions with arguments"
    (plain/providing
      [(f/one-fn :expected) :mocked
       (f/one-fn :expected :also-expected) :also-mocked]
      (is (= :mocked (f/one-fn :expected)))
      (is (= :also-mocked (f/one-fn :expected :also-expected)))
      (is (thrown-with-msg?
            ExceptionInfo #"Unexpected call.*fixtures/one-fn"
            (f/one-fn :unexpected)))
      (is (thrown-with-msg?
            ExceptionInfo #"Unexpected call.*fixtures/one-fn"
            (f/one-fn)))))

  (testing "mocks functions with argument matchers"
    (plain/providing
      [(f/one-fn (matchers/a Keyword)) :mocked
       (f/other-fn (matchers/at-least 10) (matchers/at-most 20)) :also-mocked]
      (is (= :mocked (f/one-fn :expected)))
      (is (= :also-mocked (f/other-fn 12 18)))
      (is (thrown-with-msg?
            ExceptionInfo #"Unexpected call.*fixtures/one-fn"
            (f/one-fn "unexpected")))))

  (testing "mocks functions with collection-valued arguments"
    (plain/providing
      [(f/one-fn [1 2]) :mocked]
      (is (= :mocked (f/one-fn [1 2])))))

  (testing "mocks multiple functions at once"
    (plain/providing
      [(f/one-fn) :one-fn
       (f/other-fn) :other-fn]
      (is (= :one-fn (f/one-fn)))
      (is (= :other-fn (f/other-fn)))))

  (testing "mocks private functions"
    (plain/providing
      [(#'f/pvt-fn) :mocked]
      (is (= :mocked (#'f/pvt-fn)))))

  (testing "supports dynamic return values"
    (plain/providing
      [(f/one-fn (matchers/any)) (plain/invoke identity)]
      (is (= :x (f/one-fn :x)))
      (is (= :y (f/one-fn :y)))))

  (testing "supports throwing exceptions"
    (plain/providing
      [(f/one-fn (matchers/any)) (plain/raise (ex-info "error!" {}))]
      (is (thrown-with-msg?
            ExceptionInfo #"error!"
            (f/one-fn :argument)))))

  (testing "supports calling original implementation"
    (plain/providing
      [(f/same-val (matchers/any)) (plain/invoke f/same-val)]
      (is (= :x (f/same-val :x)))
      (is (= :y (f/same-val :y)))))

  (testing "returns the evaluated body"
    (is (= :result
           (plain/providing [(f/one-fn) :result] (f/one-fn)))))

  (testing "fails at macro expansion time on malformed bindings"
    (is (thrown?
          Compiler$CompilerException
          (macroexpand '(me.pmatiello.mockfn.plain/providing
                          [(f/one-fn) :result :malformed])))))

  (testing "records calls into the call history"
    (plain/providing
      [(f/one-fn) :ret-val
       (f/other-fn :arg) :ret-val
       (f/another-fn :arg1 :arg2) :ret-val]
      (f/one-fn)
      (f/other-fn :arg)
      (f/another-fn :arg1 :arg2)
      (is (= [[#'f/one-fn]
              [#'f/other-fn :arg]
              [#'f/another-fn :arg1 :arg2]]
             @mock/*call-history*)))))

(deftest verifying-test
  (testing "mocks functions without arguments"
    (plain/verifying
      [(f/one-fn) :mocked (matchers/exactly 1)]
      (is (= :mocked (f/one-fn)))))

  (testing "mocks functions with arguments"
    (plain/verifying
      [(f/one-fn :expected) :mocked (matchers/exactly 1)
       (f/one-fn :expected :also-expected) :also-mocked (matchers/exactly 1)]
      (is (= :mocked (f/one-fn :expected)))
      (is (= :also-mocked (f/one-fn :expected :also-expected)))
      (is (thrown-with-msg?
            ExceptionInfo #"Unexpected call.*fixtures/one-fn"
            (f/one-fn :unexpected)))
      (is (thrown-with-msg?
            ExceptionInfo #"Unexpected call.*fixtures/one-fn"
            (f/one-fn)))))

  (testing "mocks functions with argument matchers"
    (plain/verifying
      [(f/one-fn (matchers/a Keyword)) :mocked (matchers/exactly 1)
       (f/other-fn (matchers/at-least 10) (matchers/at-most 20)) :also-mocked (matchers/exactly 1)]
      (is (= :mocked (f/one-fn :expected)))
      (is (= :also-mocked (f/other-fn 12 18)))
      (is (thrown-with-msg?
            ExceptionInfo #"Unexpected call.*fixtures/one-fn"
            (f/one-fn "unexpected")))))

  (testing "mocks functions with collection-valued arguments"
    (plain/verifying
      [(f/one-fn [1 2]) :mocked (matchers/exactly 1)]
      (is (= :mocked (f/one-fn [1 2])))))

  (testing "mocks multiple functions at once"
    (plain/verifying
      [(f/one-fn) :one-fn (matchers/exactly 1)
       (f/other-fn) :other-fn (matchers/exactly 1)]
      (is (= :one-fn (f/one-fn)))
      (is (= :other-fn (f/other-fn)))))

  (testing "fails if calls are not performed the expected number of times"
    (is (thrown-with-msg?
          ExceptionInfo #"Expected call.*fixtures/one-fn"
          (plain/verifying
            [(f/one-fn) :one-fn (matchers/exactly 2)]
            (is (= :one-fn (f/one-fn)))))))

  (testing "mocks private functions"
    (testing "returns configured values"
      (plain/verifying
        [(#'f/pvt-fn) :mocked (matchers/exactly 1)]
        (is (= :mocked (#'f/pvt-fn)))))

    (testing "validates the call count"
      (is (thrown-with-msg?
            ExceptionInfo #"Expected call.*fixtures/pvt-fn"
            (plain/verifying
              [(#'f/pvt-fn) :pvt-fn (matchers/exactly 2)]
              (is (= :pvt-fn (#'f/pvt-fn))))))))

  (testing "supports dynamic return values"
    (plain/verifying
      [(f/one-fn (matchers/any)) (plain/invoke identity) (matchers/exactly 2)]
      (is (= :x (f/one-fn :x)))
      (is (= :y (f/one-fn :y)))))

  (testing "supports throwing exceptions"
    (plain/verifying
      [(f/one-fn (matchers/any)) (plain/raise (ex-info "error!" {})) (matchers/exactly 1)]
      (is (thrown-with-msg?
            ExceptionInfo #"error!"
            (f/one-fn :argument)))))

  (testing "supports calling original implementation"
    (plain/verifying
      [(f/same-val (matchers/any)) (plain/invoke f/same-val) (matchers/exactly 2)]
      (is (= :x (f/same-val :x)))
      (is (= :y (f/same-val :y)))))

  (testing "returns the evaluated body"
    (is (= :result
           (plain/verifying [(f/one-fn) :result (matchers/exactly 1)] (f/one-fn)))))

  (testing "fails at macro expansion time on malformed bindings"
    (is (thrown?
          Compiler$CompilerException
          (macroexpand '(me.pmatiello.mockfn.plain/verifying
                          [(f/one-fn) :result (matchers/exactly 1) :malformed])))))

  (testing "records calls into the call history"
    (plain/verifying
      [(f/one-fn) :ret-val (matchers/exactly 1)
       (f/other-fn :arg) :ret-val (matchers/exactly 1)
       (f/another-fn :arg1 :arg2) :ret-val (matchers/exactly 1)]
      (f/one-fn)
      (f/other-fn :arg)
      (f/another-fn :arg1 :arg2)
      (is (= [[#'f/one-fn]
              [#'f/other-fn :arg]
              [#'f/another-fn :arg1 :arg2]]
             @mock/*call-history*)))))

(deftest verifying-eventually-test
  (testing "verifies function calls within the limit of attempts"
    (plain/verifying-eventually
      {:max-attempts 10 :interval-ms 20}
      [(f/one-fn) :mocked (matchers/exactly 1)]
      (future (Thread/sleep 50) (f/one-fn))))

  (testing "supports multiple mocks, arguments and matchers"
    (plain/verifying-eventually
      {:max-attempts 10 :interval-ms 20}
      [(f/one-fn :expected) :mocked (matchers/exactly 1)
       (f/other-fn (matchers/a Keyword)) :mocked (matchers/exactly 1)
       (#'f/pvt-fn [1 2]) :mocked (matchers/exactly 1)]
      (future
        (Thread/sleep 50)
        (f/one-fn :expected) (f/other-fn :expected) (#'f/pvt-fn [1 2]))))

  (testing "supports dynamic return values and exceptions"
    (plain/verifying-eventually
      {:max-attempts 10 :interval-ms 20}
      [(f/one-fn (matchers/any)) (plain/invoke identity) (matchers/exactly 1)
       (f/other-fn :expected) (plain/raise (ex-info "error!" {})) (matchers/exactly 1)]
      (future
        (Thread/sleep 50)
        (-> :expected f/one-fn f/other-fn))))

  (testing "fails after exhausting limit of attempts"
    (is (thrown-with-msg?
          ExceptionInfo #"Expected call.*fixtures/one-fn"
          (plain/verifying-eventually
            {:max-attempts 5 :interval-ms 20}
            [(f/one-fn) :mocked (matchers/exactly 2)]
            (future (f/one-fn))))))

  (testing "fails after exhausting limit of attempts, even if partially successful"
    (is (thrown-with-msg?
          ExceptionInfo #"Expected call.*fixtures/other-fn"
          (plain/verifying-eventually
            {:max-attempts 5 :interval-ms 20}
            [(f/one-fn) :mocked (matchers/exactly 1)
             (f/other-fn :expected) :mocked (matchers/exactly 1)]
            (future (f/one-fn))))))

  (testing "returns the evaluated body"
    (is (= :result
           (plain/verifying-eventually
             {:max-attempts 1 :interval-ms 0}
             [(f/one-fn) :result (matchers/exactly 1)]
             (f/one-fn)))))

  (testing "fails at macro expansion time on malformed bindings"
    (is (thrown?
          Compiler$CompilerException
          (macroexpand '(me.pmatiello.mockfn.plain/verifying-eventually
                          {:max-attempts 1 :interval-ms 0}
                          [(f/one-fn) :result (matchers/exactly 1) :malformed])))))

  (testing "fails at macro expansion time on invalid patience settings"
    (is (thrown?
          Compiler$CompilerException
          (macroexpand '(me.pmatiello.mockfn.plain/verifying-eventually
                          {:max-attempts 0}
                          [(f/one-fn) :result (matchers/exactly 1)]
                          (f/one-fn)))))
    (is (thrown?
          Compiler$CompilerException
          (macroexpand '(me.pmatiello.mockfn.plain/verifying-eventually
                          {:max-attempts "1"}
                          [(f/one-fn) :result (matchers/exactly 1)]
                          (f/one-fn)))))
    (is (thrown?
          Compiler$CompilerException
          (macroexpand '(me.pmatiello.mockfn.plain/verifying-eventually
                          {:interval-ms "20"}
                          [(f/one-fn) :result (matchers/exactly 1)]
                          (f/one-fn))))))

  (testing "applies default values for max-attempts and interval-ms when missing"
    (plain/verifying-eventually
      nil
      [(f/one-fn) :mocked (matchers/exactly 1)]
      (f/one-fn)))

  (testing "records calls into the call history"
    (plain/verifying-eventually
      {:max-attempts 1 :interval-ms 0}
      [(f/one-fn) :ret-val (matchers/exactly 1)
       (f/other-fn :arg) :ret-val (matchers/exactly 1)
       (f/another-fn :arg1 :arg2) :ret-val (matchers/exactly 1)]
      (f/one-fn)
      (f/other-fn :arg)
      (f/another-fn :arg1 :arg2)
      (is (= [[#'f/one-fn]
              [#'f/other-fn :arg]
              [#'f/another-fn :arg1 :arg2]]
             @mock/*call-history*)))))

(deftest match-ordering-test
  (testing "prefers the first declared matching stub regardless of extra bindings"
    (let [test* (fn [extra-count]
                  (let [base-bindings  [`(f/one-fn :expected) :exact
                                        `(f/one-fn (matchers/any)) :any]
                        extra-bindings (mapcat (fn [n] [`(f/one-fn ~n) n]) (range extra-count))
                        bindings       (vec (concat base-bindings extra-bindings))]
                    (eval `(plain/providing ~bindings (f/one-fn :expected)))))]
      (is (every? #{:exact} (map test* (range 100)))))))

(deftest nesting-test
  (testing "definitions can be nested"
    (plain/providing [(f/one-fn :argument) :result]
      (plain/providing [(f/other-fn :argument) :result]
        (is (= :result (f/one-fn :argument)))
        (is (= :result (f/other-fn :argument))))))

  (testing "lexical scope is respected"
    (plain/providing [(f/one-fn) :outer]
      (plain/providing [(f/one-fn) :inner]
        (is (= :inner (f/one-fn))))
      (is (= :outer (f/one-fn)))))

  (testing "inner definitions for a var completely override outer definitions"
    (plain/providing [(f/one-fn :lost) :lost]
      (plain/providing [(f/one-fn :argument) :result]
        (is (thrown? ExceptionInfo (f/one-fn :lost)))
        (is (= :result (f/one-fn :argument))))))

  (testing "call history is carried from outer to inner lexical scope"
    (plain/providing
      [(f/one-fn) :ret-val]
      (f/one-fn)
      (is (= [[#'f/one-fn]] @mock/*call-history*))
      (plain/providing
        [(f/other-fn :arg1) :ret-val]
        (f/other-fn :arg1)
        (is (= [[#'f/one-fn] [#'f/other-fn :arg1]] @mock/*call-history*)))
      (plain/verifying
        [(f/other-fn :arg2) :ret-val (matchers/any)]
        (f/other-fn :arg2)
        (is (= [[#'f/one-fn] [#'f/other-fn :arg2]] @mock/*call-history*)))
      (plain/verifying-eventually
        {:max-attempts 1 :interval-ms 0}
        [(f/other-fn :arg3) :ret-val (matchers/any)]
        (f/other-fn :arg3)
        (is (= [[#'f/one-fn] [#'f/other-fn :arg3]] @mock/*call-history*)))
      (is (= [[#'f/one-fn]] @mock/*call-history*)))
    (is (nil? mock/*call-history*))))
