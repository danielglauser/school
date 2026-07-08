(ns denofclojure.course
  (:require [malli.core :as malli]
            [malli.generator :as malli-gen]))

(def Course
  [:map
   [:id :string]
   [:name :string]
   [:content :string]])

(def CourseCatalog
  [:vector #'Course])

(defn get-course-catalog
  "Callable entry point to the application."
  []
  (let [courses (malli-gen/generate CourseCatalog)]
    courses))
