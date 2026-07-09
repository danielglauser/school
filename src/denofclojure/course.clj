(ns denofclojure.course
  (:require [denofclojure.schema :as schema]
            [malli.generator :as malli-gen]))

(def Course schema/Course)
(def CourseInstance schema/CourseInstance)
(def CourseCatalog schema/CourseCatalog)

(defn get-course-catalog
  "Callable entry point to the application."
  []
  (malli-gen/generate CourseCatalog))
