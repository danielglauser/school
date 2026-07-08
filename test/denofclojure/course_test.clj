(ns denofclojure.course-test
  (:require [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]
            [denofclojure.course :as course]
            [malli.core :as malli]
            [malli.generator :as malli-gen]))

(deftest test-course-schema
  (testing "Course schema is a valid malli schema"
    (is (malli/schema? (malli/schema course/Course))))
  (testing "valid course data passes validation"
    (let [valid-course {:id "abc123" :name "Intro to Clojure" :content "Basics of FP"}]
      (is (malli/validate course/Course valid-course))))
  (testing "invalid course data fails validation"
    (let [invalid-course {:id 42 :name "Bad" :content "wrong types"}]
      (is (not (malli/validate course/Course invalid-course))))))

(deftest test-course-catalog-schema
  (testing "CourseCatalog schema is a valid malli schema"
    (is (malli/schema? (malli/schema course/CourseCatalog))))
  (testing "CourseCatalog is a vector of Course"
    (let [catalog [{:id "c1" :name "Course 1" :content "content1"}
                   {:id "c2" :name "Course 2" :content "content2"}]]
      (is (malli/validate course/CourseCatalog catalog))))
  (testing "empty catalog is valid"
    (is (malli/validate course/CourseCatalog []))))

(deftest test-get-course-catalog
  (testing "get-course-catalog returns a valid CourseCatalog"
    (let [catalog (course/get-course-catalog)]
      (is (malli/validate course/CourseCatalog catalog))
      (is (vector? catalog))
      (is (every? #(malli/validate course/Course %) catalog))))
  (testing "generated courses have required string fields"
    (let [catalog (course/get-course-catalog)
          first-course (first catalog)]
      (is (string? (:id first-course)))
      (is (string? (:name first-course)))
      (is (string? (:content first-course))))))

;; --- Property-based tests (via test.check) ---

(defspec get-course-catalog-always-returns-valid-catalog 100
  (prop/for-all [_ gen/any]
    (malli/validate course/CourseCatalog (course/get-course-catalog))))

(defspec generated-courses-always-have-required-string-fields 100
  (prop/for-all [course (malli-gen/generator course/Course)]
    (and (string? (:id course))
         (string? (:name course))
         (string? (:content course))
         (malli/validate course/Course course))))

(defspec course-catalogs-generated-from-schema-are-always-valid 50
  (prop/for-all [catalog (malli-gen/generator course/CourseCatalog)]
    (and (vector? catalog)
         (every? #(malli/validate course/Course %) catalog)
         (malli/validate course/CourseCatalog catalog))))