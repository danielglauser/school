(ns denofclojure.course
  (:require [denofclojure.schema :as schema]
            [malli.generator :as malli-gen]))

(def Course schema/Course)
(def CourseInstance schema/CourseInstance)
(def CourseCatalog schema/CourseCatalog)

(def current-courses-count 10)

(defn get-course-catalog
  "Callable entry point to the application."
  []
  (malli-gen/generate CourseCatalog))

(defn get-current-courses
  "Returns sample data for currently offered course instances."
  []
  (mapv #(assoc % :current true)
        (malli-gen/sample CourseInstance {:size current-courses-count})))
