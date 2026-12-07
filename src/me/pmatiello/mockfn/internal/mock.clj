(ns me.pmatiello.mockfn.internal.mock
  "Internal mock implementation."
  (:require [clojure.string :as str]
            [me.pmatiello.mockfn.matchers :as matchers])
  (:import (me.pmatiello.mockfn.matchers Matcher)))

(def ^:dynamic *call-history*
  "The atom containing the call history for the currently active mocking scope.

   Is `nil` when called outside a mocking scope. The history may be incomplete
   when mocked functions are called from threads that do not inherit the
   current dynamic bindings, such as manually created `Thread` instances."
  nil)

(defn ^:private matches-arg?
  [[expected arg]]
  (if (instance? Matcher expected)
    (matchers/matches? expected arg)
    (= expected arg)))

(defn ^:private expand
  [expected args]
  (if (instance? Matcher expected)
    (matchers/expand expected args)
    [expected]))

(defn ^:private matches-args?
  [rule args]
  (let [expected          (:args rule)
        args*             (-> (map #(subvec args %) (range (count args)))
                              (concat (repeat [])))
        expected*         (->> args* (map expand expected) (mapcat identity))
        arity-matches?    (= (count expected*) (count args))
        each-arg-matches? (every? matches-arg? (map vector expected* args))]
    (and arity-matches? each-arg-matches? rule)))

(defn ^:private for-args
  [rules args]
  (let [rule (some #(matches-args? % args) rules)]
    (or rule ::unexpected-call)))

(defn ^:private unexpected-call [func args]
  (format "Unexpected call to %s with args %s." func args))

(defn ^:private return-value-for
  [func spec args]
  (when *call-history*
    (swap! *call-history* conj (concat [(:fn spec)] args)))
  (let [spec*   (-> spec :rules (for-args args))
        ret-val (:ret-val spec*)]
    (when (= spec* ::unexpected-call)
      (throw (ex-info (unexpected-call func args) {})))
    (-> spec* :calls (swap! inc))
    (if (-> ret-val meta ::invoke-fn)
      (apply ret-val args)
      ret-val)))

(defn mock [func spec]
  "Creates a mock function that returns predefined values when called with
  expected arguments."
  (with-meta
    (fn [& args] (return-value-for func spec (into [] args)))
    spec))

(defn ^:private arg->str [arg]
  (cond
    (instance? Matcher arg) (matchers/description arg)
    :else (pr-str arg)))

(defn ^:private call->str [function args]
  (->> (cons function args)
       (mapv arg->str)
       (str/join " ")))

(defn ^:private doesnt-match [function args matcher times-called]
  (format "Expected call (%s) %s times, received %s."
          (call->str function args) (matchers/description matcher) times-called))

(defn verify [mock]
  "Verifies that the given mock function was called the expected number of
  times with the expected arguments."
  (doseq [rule     (-> mock meta :rules)
          expected (:expected rule)]
    (let [times-called (-> rule :calls deref)]
      (when-not (matchers/matches? expected times-called)
        (throw (ex-info (doesnt-match (-> mock meta :fn) (:args rule) expected times-called) {}))))))

(defn matches-call?
  "Returns whether `call` matches `expected`.

   Both are call entries whose first element is a function Var and whose
   remaining elements are arguments. The function Var must match exactly;
   arguments use the mock argument-matching rules, including matchers."
  [expected call]
  (let [[expected-fn & expected-args] expected
        [call-fn & call-args] call]
    (-> (and (= expected-fn call-fn)
             (matches-args? {:args expected-args} (into [] call-args)))
        boolean)))
