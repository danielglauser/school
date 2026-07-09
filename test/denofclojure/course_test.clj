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

(deftest test-course-instance-schema
  (testing "CourseInstance schema is a valid malli schema"
    (is (malli/schema? (malli/schema course/CourseInstance))))
  (testing "valid course instance data passes validation"
    (let [valid-instance {:id "abc123"
                          :name "Intro to Clojure"
                          :content "Basics of FP"
                          :start-date #inst "2026-01-15T00:00:00.000-00:00"
                          :end-date #inst "2026-05-15T00:00:00.000-00:00"
                          :current true
                          :teacher {:id "t1"
                                    :name "Dr. Lambda"
                                    :age 45
                                    :teaching []}
                          :registered-students [{:id "s1"
                                                 :name "Ada"
                                                 :age 30
                                                 :registered-courses []}]}]
      (is (malli/validate course/CourseInstance valid-instance))))
  (testing "course without instance fields fails CourseInstance validation"
    (let [plain-course {:id "abc123" :name "Intro to Clojure" :content "Basics of FP"}]
      (is (not (malli/validate course/CourseInstance plain-course)))))
  (testing "invalid course instance data fails validation"
    (let [invalid-instance {:id 42
                            :name "Bad"
                            :content "wrong types"
                            :start-date "not-a-date"
                            :end-date "also-not"
                            :current "yes"
                            :teacher "not-a-teacher"
                            :registered-students "nope"}]
      (is (not (malli/validate course/CourseInstance invalid-instance))))))

(deftest test-course-catalog-schema
  (testing "CourseCatalog schema is a valid malli schema"
    (is (malli/schema? (malli/schema course/CourseCatalog))))
  (testing "CourseCatalog is a vector of CourseInstance"
    (let [teacher {:id "t1" :name "Dr. Lambda" :age 45 :teaching []}
          catalog [{:id "c1"
                    :name "Course 1"
                    :content "content1"
                    :start-date #inst "2026-01-01T00:00:00.000-00:00"
                    :end-date #inst "2026-06-01T00:00:00.000-00:00"
                    :current true
                    :teacher teacher
                    :registered-students []}
                   {:id "c2"
                    :name "Course 2"
                    :content "content2"
                    :start-date #inst "2025-09-01T00:00:00.000-00:00"
                    :end-date #inst "2025-12-15T00:00:00.000-00:00"
                    :current false
                    :teacher teacher
                    :registered-students []}]]
      (is (malli/validate course/CourseCatalog catalog))))
  (testing "vector of plain Course values is not a valid CourseCatalog"
    (let [catalog [{:id "c1" :name "Course 1" :content "content1"}
                   {:id "c2" :name "Course 2" :content "content2"}]]
      (is (not (malli/validate course/CourseCatalog catalog)))))
  (testing "empty catalog is valid"
    (is (malli/validate course/CourseCatalog []))))

(deftest test-get-course-catalog
  (testing "get-course-catalog returns a valid CourseCatalog"
    (let [catalog (course/get-course-catalog)]
      (is (malli/validate course/CourseCatalog catalog))
      (is (vector? catalog))
      (is (every? #(malli/validate course/CourseInstance %) catalog))))
  (testing "generated course instances have required fields"
    (let [catalog (course/get-course-catalog)
          first-course (first catalog)]
      (when first-course
        (is (string? (:id first-course)))
        (is (string? (:name first-course)))
        (is (string? (:content first-course)))
        (is (inst? (:start-date first-course)))
        (is (inst? (:end-date first-course)))
        (is (boolean? (:current first-course)))
        (is (map? (:teacher first-course)))
        (is (string? (get-in first-course [:teacher :id])))
        (is (vector? (get-in first-course [:teacher :teaching])))
        (is (vector? (:registered-students first-course)))))))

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

(defspec generated-course-instances-always-have-required-fields 100
  (prop/for-all [instance (malli-gen/generator course/CourseInstance)]
    (and (string? (:id instance))
         (string? (:name instance))
         (string? (:content instance))
         (inst? (:start-date instance))
         (inst? (:end-date instance))
         (boolean? (:current instance))
         (map? (:teacher instance))
         (string? (get-in instance [:teacher :id]))
         (vector? (get-in instance [:teacher :teaching]))
         (vector? (:registered-students instance))
         (malli/validate course/CourseInstance instance))))

(defspec course-catalogs-generated-from-schema-are-always-valid 50
  (prop/for-all [catalog (malli-gen/generator course/CourseCatalog)]
    (and (vector? catalog)
         (every? #(malli/validate course/CourseInstance %) catalog)
         (malli/validate course/CourseCatalog catalog))))
