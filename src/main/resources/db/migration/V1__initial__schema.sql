CREATE TABLE users(id INT AUTO_INCREMENT PRIMARY KEY,email VARCHAR(255) UNIQUE NOT NULL
                  ,password VARCHAR(255) NOT NULL
                  ,role ENUM('ANALYST','RULE_MANAGER','ADMIN') NOT NULL
                  ,account_status BOOLEAN NOT NULL DEFAULT true
                  ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                  ,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL);

CREATE TABLE rules(id INT AUTO_INCREMENT PRIMARY KEY,rule_code VARCHAR(50) NOT NULL UNIQUE
                  ,rule_name VARCHAR(255) NOT NULL ,description TEXT NOT NULL
                  ,enabled BOOLEAN NOT NULL DEFAULT true,active_version_id INT
                  ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                  ,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL);

CREATE TABLE rule_versions(id INT AUTO_INCREMENT PRIMARY KEY,rule_id INT NOT NULL
                          ,version INT NOT NULL ,configuration JSON NOT NULL
                          ,created_by INT NOT NULL
                          ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                          ,CONSTRAINT fk_rule FOREIGN KEY(rule_id) REFERENCES rules(id) ON DELETE RESTRICT
                          ,CONSTRAINT fk_created_by FOREIGN KEY(created_by) REFERENCES users(id) ON DELETE RESTRICT
                          ,CONSTRAINT uc_rule_version UNIQUE(rule_id,version)
                          ,CONSTRAINT chk_version CHECK ( version>0 )
                          ,CONSTRAINT uc_rule_versions UNIQUE(rule_id,id));

ALTER TABLE rules ADD CONSTRAINT fk_rule_active_version_id FOREIGN KEY (id,active_version_id) REFERENCES rule_versions(rule_id,id) ON DELETE RESTRICT;

CREATE TABLE decisions(id INT AUTO_INCREMENT PRIMARY KEY,source_system VARCHAR(100) NOT NULL
                      ,transaction_id VARCHAR(255) NOT NULL, sender_id VARCHAR(255) NOT NULL
                      ,receiver_id VARCHAR(255) NOT NULL, amount DECIMAL(19,4) NOT NULL
                      ,currency CHAR(3) NOT NULL, transaction_timestamp DATETIME(3) NOT NULL
                      ,risk_score INT NOT NULL, decision ENUM('ALLOW','REVIEW','BLOCK') NOt NULL
                      ,decision_reasons JSON NOT NULL,decision_timestamp DATETIME(3) NOT NULL
                      ,CONSTRAINT uc_decision_source UNIQUE(source_system,transaction_id)
                      ,CONSTRAINT chk_risk_score CHECK ( risk_score BETWEEN 0 AND 100)
                      ,CONSTRAINT chk_amount CHECK ( amount>0 ));

CREATE TABLE decision_rule_results(id INT AUTO_INCREMENT PRIMARY KEY,decision_id INT NOT NULL
                                  ,rule_version_id INT NOT NULL ,triggered BOOLEAN NOT NULL
                                  ,contribution_score INT NOT NULL
                                  ,evaluation_details JSON NOT NULL
                                  ,CONSTRAINT uc_decision_rules_results UNIQUE(decision_id,rule_version_id)
                                  ,CONSTRAINT fk_decision_id FOREIGN KEY(decision_id) REFERENCES decisions(id) ON DELETE RESTRICT
                                  ,CONSTRAINT fk_rule_version_id FOREIGN KEY(rule_version_id) REFERENCES rule_versions(id) ON DELETE RESTRICT
                                  ,CONSTRAINT chk_contribution_score CHECK ( contribution_score>=0 ));

CREATE TABLE alerts(id INT AUTO_INCREMENT PRIMARY KEY,decision_id INT NOT NULL UNIQUE
                    ,severity ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL,status ENUM('OPEN','INVESTIGATING','RESOLVED') NOT NULL DEFAULT 'OPEN'
                    ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                    ,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL
                    ,CONSTRAINT fk_alerts_decision_id FOREIGN KEY(decision_id) REFERENCES decisions(id) ON DELETE RESTRICT );

CREATE TABLE cases(id INT AUTO_INCREMENT PRIMARY KEY,case_reference VARCHAR(255) NOT NULL UNIQUE ,title VARCHAR(255) NOT NULL
                  ,description TEXT NOT NULL ,status ENUM('OPEN','INVESTIGATING','CLOSED') NOT NULL DEFAULT 'OPEN'
                  ,priority ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL,assigned_to INT
                  ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                  ,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL
                  ,closed_at TIMESTAMP DEFAULT NULL
                  ,CONSTRAINT fk_case_user_id FOREIGN KEY(assigned_to) REFERENCES users(id) ON DELETE RESTRICT);

CREATE TABLE case_alerts(id INT AUTO_INCREMENT PRIMARY KEY,case_id INT NOT NULL
                        ,alert_id INT NOT NULL, CONSTRAINT uc_case_alerts UNIQUE(case_id,alert_id)
                        ,CONSTRAINT uc_alert_id UNIQUE(alert_id),CONSTRAINT fk_case_id FOREIGN KEY (case_id) REFERENCES cases(id) ON DELETE RESTRICT
                        ,CONSTRAINT fk_alert_id FOREIGN KEY (alert_id) REFERENCES alerts(id) ON DELETE RESTRICT);

CREATE TABLE case_events(id INT AUTO_INCREMENT PRIMARY KEY,case_id INT NOT NULL
                        ,actor_user_id INT NOT NULL, event_type ENUM('CASE_CREATED','CASE_ASSIGNED','STATUS_CHANGED'
                        ,'ALERT_LINKED','ALERT_UNLINKED','INVESTIGATION_NOTE','CASE_CLOSED') NOT NULL,event_description TEXT NOT NULL
                        ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                        ,CONSTRAINT fk_event_case_id FOREIGN KEY (case_id) REFERENCES cases(id) ON DELETE RESTRICT
                        ,CONSTRAINT fk_event_actor_id FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE RESTRICT);

CREATE TABLE audit_logs(id INT AUTO_INCREMENT PRIMARY KEY,actor_user_id INT NULL
                       ,action VARCHAR(100) NOT NULL,entity_type VARCHAR(100) NOT NULL
                       ,entity_id VARCHAR(255) NOT NULL,details JSON NOT NULL
                       ,ip_address VARCHAR(45),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                       ,CONSTRAINT fk_audit_actor_id FOREIGN KEY(actor_user_id) REFERENCES users(id) ON DELETE RESTRICT);

CREATE TABLE ground_truth(id INT AUTO_INCREMENT PRIMARY KEY,decision_id INT NOT NULL UNIQUE
                         ,actual_outcome ENUM('FRAUD','LEGITIMATE') NOT NULL,verified_by INT NOT NULL
                         ,verification_source VARCHAR(255) NOT NULL,notes TEXT
                         ,verified_at TIMESTAMP NOT NULL,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                         ,CONSTRAINT fk_verified_by_user FOREIGN KEY(verified_by) REFERENCES users(id) ON DELETE RESTRICT
                         ,CONSTRAINT fk_decision_id_ground FOREIGN KEY(decision_id) REFERENCES decisions(id) ON DELETE RESTRICT);

CREATE TABLE eval_runs(id INT AUTO_INCREMENT PRIMARY KEY,run_name VARCHAR(100) NOT NULL
                      ,started_by INT NOT NULL,total_evaluated INT NOT NULL
                      ,true_positives INT NOT NULL,true_negatives INT NOT NULL
                      ,false_positives INT NOT NULL,false_negatives INT NOT NULL
                      ,precision_score DECIMAL(7,4),recall DECIMAL(7,4),false_positive_rate DECIMAL(7,4)
                      ,false_negative_rate DECIMAL(7,4),started_at TIMESTAMP NOT NULL
                      ,completed_at TIMESTAMP DEFAULT NULL
                      ,status ENUM('RUNNING','COMPLETED','FAILED') NOT NULL
                      ,CONSTRAINT fk_eval_user FOREIGN KEY(started_by) REFERENCES users(id) ON DELETE RESTRICT
                      ,CONSTRAINT chk_total_evaluated CHECK ( total_evaluated>=0 )
                      ,CONSTRAINT chk_true_positives CHECK ( true_positives>=0 )
                      ,CONSTRAINT chk_true_negatives CHECK ( true_negatives>=0 )
                      ,CONSTRAINT chk_false_positives CHECK ( false_positives>=0 )
                      ,CONSTRAINT chk_false_negatives CHECK ( false_negatives>=0 )
                      ,CONSTRAINT chk_total_eval_result CHECK ( true_positives+true_negatives+false_positives+false_negatives=total_evaluated));


CREATE TABLE refresh_tokens(id INT AUTO_INCREMENT PRIMARY KEY,user_id INT NOT NULL,refresh_token_hash VARCHAR(64) UNIQUE NOT NULL
                    ,expires_at TIMESTAMP NOT NULL ,revoked Boolean NOT NULL DEFAULT false
                    ,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
                    ,CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT );