(ns denofclojure.course
  (:require [malli.core :as malli]
            [malli.generator :as malli-gen]
            [malli.util :as mu]))

(def Course
  [:map
   [:id :string]
   [:name :string]
   [:content :string]])

(def CourseInstance
  (mu/merge
   #'Course
   [:map
    [:start-date inst?]
    [:end-date inst?]
    [:current :boolean]]))

(def CourseCatalog
  [:vector #'CourseInstance])

(defn get-course-catalog
  "Callable entry point to the application."
  []
  (let [courses (malli-gen/generate CourseCatalog)]
    courses))
