(ns denofclojure.school-test
  (:require [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]
            [denofclojure.school :as school]
            [denofclojure.course :as course]
            [denofclojure.schema :as schema]
            [malli.core :as malli]))

(deftest test-courses
  (testing "The course catalog is adheres to the schema"
    (let [courses (school/get-course-catalog)]
      (is (malli/validate schema/CourseCatalog courses)))))

;; --- Property-based test (via test.check) ---

(defspec school-get-course-catalog-always-returns-valid-data 50
  (prop/for-all [_ gen/any]
    (malli/validate schema/CourseCatalog (school/get-course-catalog))))
